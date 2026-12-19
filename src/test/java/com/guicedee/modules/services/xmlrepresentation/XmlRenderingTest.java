// SPDX-License-Identifier: Apache-2.0
package com.guicedee.modules.services.xmlrepresentation;

import com.guicedee.client.utils.Pair;
import jakarta.xml.bind.annotation.XmlElement;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XmlRenderingTest {
    public static class FormattedPayload implements IXmlRepresentation<FormattedPayload> {
        public String name;

        @Override
        public boolean isFormattedOutput() {
            return true;
        }

        @Override
        public boolean isFragment() {
            return false;
        }
    }

    public static class XmlPair extends Pair<String, Integer> implements IXmlRepresentation<XmlPair> {
        @Override
        @XmlElement
        public String getKey() {
            return super.getKey();
        }

        @Override
        @XmlElement
        public Integer getValue() {
            return super.getValue();
        }
    }

    @Test
    void plainTypesHonorFormattingAndFragmentOptions() {
        var plain = new XmlParsingTest.PlainPayload();
        plain.name = "fixture";
        assertEquals("<PlainPayload><name>fixture</name></PlainPayload>", plain.toXml());

        var formatted = new FormattedPayload();
        formatted.name = plain.name;
        String xml = formatted.toXml();

        assertTrue(xml.startsWith("<?xml "));
        assertTrue(xml.lines().anyMatch(line -> line.startsWith(" ") && line.strip().equals("<name>fixture</name>")));
        assertEquals(formatted.name, formatted.fromXml(xml, FormattedPayload.class).name);
    }

    @Test
    void marshalsPairKeyAndValue() {
        var pair = new XmlPair();
        pair.setKey("status");
        pair.setValue(7);

        String xml = pair.toXml();

        assertTrue(xml.startsWith("<XmlPair>"), xml);
        assertTrue(xml.contains("<key>status</key>"), xml);
        assertTrue(xml.contains("<value>7</value>"), xml);
    }

    @Test
    void wrapsPairWithMissingValue() {
        var pair = new XmlPair();
        pair.setKey("status");

        var failure = assertThrows(XmlRenderException.class, pair::toXml);

        assertInstanceOf(NullPointerException.class, failure.getCause());
    }
}
