// SPDX-License-Identifier: Apache-2.0
package com.guicedee.modules.services.xmlrepresentation;

import jakarta.xml.bind.annotation.XmlRootElement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class XmlParsingTest {
    @XmlRootElement(name = "payload")
    public static class RootPayload implements IXmlRepresentation<RootPayload> {
        public String name;
    }

    public static class PlainPayload implements IXmlRepresentation<PlainPayload> {
        public String name;
    }

    public static class PayloadWithoutDefaultConstructor implements IXmlRepresentation<PayloadWithoutDefaultConstructor> {
        public PayloadWithoutDefaultConstructor(String name) {}
    }

    @Test
    void roundTripsRootAndPlainTypes() {
        var root = new RootPayload();
        root.name = "root & ordinary text";
        assertEquals(root.name, root.fromXml(root.toXml(), RootPayload.class).name);

        var plain = new PlainPayload();
        plain.name = "plain & ordinary text";
        assertEquals(plain.name, plain.fromXml(plain.toXml(), PlainPayload.class).name);
    }

    @Test
    void readsOrdinaryXmlWithExternalEntityResolutionEnabled() {
        var reader = new RootPayload() {
            @Override
            public boolean isResolveExternalEntities() {
                return true;
            }
        };

        var parsed = reader.fromXml("<payload><name>ordinary text</name></payload>", RootPayload.class);
        assertEquals("ordinary text", parsed.name);
    }

    @Test
    void wrapsMissingDefaultConstructorWithTargetTypeAndCause() {
        var reader = new PayloadWithoutDefaultConstructor("fixture");
        var failure = assertThrows(XmlRenderException.class,
                () -> reader.fromXml("<payload/>", PayloadWithoutDefaultConstructor.class));

        assertEquals("Unable to unmarshal XML as " + PayloadWithoutDefaultConstructor.class.getName(),
                failure.getMessage());
        assertInstanceOf(NoSuchMethodException.class, failure.getCause());
    }

    @Test
    void defaultsDoNotExpandExternalEntities(@TempDir Path tempDir) throws Exception {
        Path entity = Files.writeString(tempDir.resolve("entity.txt"), "fixture content");
        String xml = """
                <!DOCTYPE payload [<!ENTITY fixture SYSTEM "%s">]>
                <payload><name>&fixture;</name></payload>
                """.formatted(entity.toUri());

        assertThrows(XmlRenderException.class, () -> new RootPayload().fromXml(xml, RootPayload.class));
        assertThrows(XmlRenderException.class, () -> new PlainPayload().fromXml(xml, PlainPayload.class));
    }

    @Test
    void defaultsIgnoreExternalDtds(@TempDir Path tempDir) {
        String xml = """
                <!DOCTYPE payload SYSTEM "%s">
                <payload><name>ordinary text</name></payload>
                """.formatted(tempDir.resolve("missing.dtd").toUri());

        assertEquals("ordinary text", new RootPayload().fromXml(xml, RootPayload.class).name);
        assertEquals("ordinary text", new PlainPayload().fromXml(xml, PlainPayload.class).name);
    }

    @Test
    void dtdOptInSupportsInternalEntitiesAndStillBlocksExternalDtds(@TempDir Path tempDir) throws Exception {
        var reader = new RootPayload() {
            @Override
            public boolean isSupportDTD() {
                return true;
            }
        };
        String internalDtd = """
                <!DOCTYPE payload [<!ENTITY fixture "internal text">]>
                <payload><name>&fixture;</name></payload>
                """;
        assertEquals("internal text", reader.fromXml(internalDtd, RootPayload.class).name);

        Path dtd = Files.writeString(tempDir.resolve("blocked.dtd"), "<!ELEMENT payload ANY>");
        String externalDtd = """
                <!DOCTYPE payload SYSTEM "%s">
                <payload><name>ordinary text</name></payload>
                """.formatted(dtd.toUri());
        assertThrows(XmlRenderException.class, () -> reader.fromXml(externalDtd, RootPayload.class));
    }
}
