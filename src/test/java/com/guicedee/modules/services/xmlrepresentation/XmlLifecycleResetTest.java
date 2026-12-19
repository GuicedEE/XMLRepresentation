// SPDX-License-Identifier: Apache-2.0
package com.guicedee.modules.services.xmlrepresentation;

import com.guicedee.client.services.lifecycle.IGuicePreDestroy;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBContextFactory;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.annotation.XmlRootElement;
import org.glassfish.jaxb.runtime.v2.ContextFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Owner-level evidence for the XML representation lifecycle reset (GuicedEE/Services#172).
 * <p>
 * The shared JAXB context cache is observable through the JAXB factory that creates each context. Generation A and
 * generation B select different factories through the standard {@code jakarta.xml.bind.JAXBContextFactory} setting; the
 * discovered pre-destroy hook is the only thing that lets B build its own context for the same payload type.
 */
class XmlLifecycleResetTest {
    private static final String FACTORY_PROPERTY = JAXBContext.JAXB_CONTEXT_FACTORY;

    @XmlRootElement(name = "payload")
    public static class Payload implements IXmlRepresentation<Payload> {
        public String name;

        public Payload() {}

        Payload(String name) {
            this.name = name;
        }
    }

    public abstract static class CountingFactory implements JAXBContextFactory {
        abstract AtomicInteger created();

        @Override
        public JAXBContext createContext(Class<?>[] classes, Map<String, ?> properties) throws JAXBException {
            created().incrementAndGet();
            return ContextFactory.createContext(classes, (Map<String, Object>) properties);
        }

        @Override
        public JAXBContext createContext(String contextPath, ClassLoader loader, Map<String, ?> properties)
                throws JAXBException {
            created().incrementAndGet();
            return ContextFactory.createContext(contextPath, loader, (Map<String, Object>) properties);
        }
    }

    public static final class FactoryA extends CountingFactory {
        static final AtomicInteger CREATED = new AtomicInteger();

        @Override
        AtomicInteger created() {
            return CREATED;
        }
    }

    public static final class FactoryB extends CountingFactory {
        static final AtomicInteger CREATED = new AtomicInteger();

        @Override
        AtomicInteger created() {
            return CREATED;
        }
    }

    private String originalFactory;

    private static IGuicePreDestroy<?> hook() {
        return new XmlContextShutdown();
    }

    @BeforeEach
    void isolate() {
        originalFactory = System.getProperty(FACTORY_PROPERTY);
        hook().onDestroy();
        FactoryA.CREATED.set(0);
        FactoryB.CREATED.set(0);
    }

    @AfterEach
    void restore() {
        try {
            hook().onDestroy();
        } finally {
            if (originalFactory == null) System.clearProperty(FACTORY_PROPERTY);
            else System.setProperty(FACTORY_PROPERTY, originalFactory);
        }
    }

    private static String roundTrip(String name) {
        var xml = new Payload(name).toXml();
        var read = new Payload().fromXml(xml, Payload.class);
        assertEquals(name, read.name);
        return xml;
    }

    @Test
    void eachGenerationBuildsOneContextAndTheHookInvalidatesTheNext() {
        System.setProperty(FACTORY_PROPERTY, FactoryA.class.getName());
        assertTrue(roundTrip("a").contains("<name>a</name>"));
        roundTrip("a-again");
        assertEquals(1, FactoryA.CREATED.get(), "marshal and unmarshal share one context within a generation");
        assertEquals(0, FactoryB.CREATED.get());

        // Without the hook the cache keeps serving A, whatever the setting says now.
        System.setProperty(FACTORY_PROPERTY, FactoryB.class.getName());
        roundTrip("still-a");
        assertEquals(1, FactoryA.CREATED.get());
        assertEquals(0, FactoryB.CREATED.get(), "B must not run before the cache is released");

        hook().onDestroy();
        assertTrue(roundTrip("b").contains("<name>b</name>"));
        roundTrip("b-again");
        assertEquals(1, FactoryA.CREATED.get(), "A's factory is never consulted again");
        assertEquals(1, FactoryB.CREATED.get(), "B builds exactly one context of its own");

        hook().onDestroy();
        System.setProperty(FACTORY_PROPERTY, FactoryA.class.getName());
        roundTrip("a-second-run");
        assertEquals(2, FactoryA.CREATED.get(), "a later generation recreates rather than inherits");
        assertEquals(1, FactoryB.CREATED.get());
    }

    @Test
    void contextIdentityDoesNotSurviveTheHook() throws Exception {
        var first = XmlContexts.get(Payload.class);
        assertSame(first, XmlContexts.get(Payload.class));
        hook().onDestroy();
        assertNotSame(first, XmlContexts.get(Payload.class));
    }

    @Test
    void failedContextCreationCanBeRetried() {
        System.setProperty(FACTORY_PROPERTY, "com.guicedee.test.MissingJaxbContextFactory");
        var failure = assertThrows(XmlRenderException.class, () -> new Payload("first").toXml());
        assertEquals("Unable to create JAXB context for " + Payload.class.getName(), failure.getMessage());
        assertInstanceOf(JAXBException.class, failure.getCause());

        System.setProperty(FACTORY_PROPERTY, FactoryA.class.getName());
        roundTrip("retry");
        assertEquals(1, FactoryA.CREATED.get());
    }

    @Test
    void hookReleasesTheCachedContextAndItsBoundTypes() throws Exception {
        var context = new WeakReference<>(XmlContexts.get(Payload.class));
        hook().onDestroy();
        for (int attempt = 0; attempt < 50 && context.get() != null; attempt++) {
            System.gc();
            Thread.sleep(50);
        }
        assertNull(context.get(), "the JAXB context is still reachable after destroy");
    }

    @Test
    void hookIsRegisteredAsAModuleProviderIdempotentAndRunsLastOnShutdown() throws Exception {
        var provides = XmlContextShutdown.class.getModule().getDescriptor().provides().stream()
                .filter(p -> p.service().equals(IGuicePreDestroy.class.getName()))
                .findFirst()
                .orElseThrow();
        assertEquals(java.util.List.of(XmlContextShutdown.class.getName()), provides.providers());
        hook().onDestroy();
        hook().onDestroy();
        assertNotNull(XmlContexts.get(Payload.class));
        assertEquals(Integer.MAX_VALUE, hook().shutdownSortOrder());
    }
}
