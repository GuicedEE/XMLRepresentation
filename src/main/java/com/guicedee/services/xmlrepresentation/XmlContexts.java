package com.guicedee.modules.services.xmlrepresentation;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;

import java.util.HashMap;
import java.util.Map;

/**
 * Shared JAXB context cache for XML representation operations.
 * <p>
 * This cache avoids repeated {@link JAXBContext} creation when marshalling or
 * unmarshalling the same types. The shutdown hook clears it between Guice lifecycles.
 */
class XmlContexts {
    private static final Map<Class<?>, JAXBContext> contexts = new HashMap<>();

    static synchronized JAXBContext get(Class<?> type) throws JAXBException {
        JAXBContext context = contexts.get(type);
        if (context == null) {
            context = JAXBContext.newInstance(type);
            contexts.put(type, context);
        }
        return context;
    }

    static synchronized void clear() {
        contexts.clear();
    }

    /**
     * Utility class; no instances.
     */
    private XmlContexts() {}
}
