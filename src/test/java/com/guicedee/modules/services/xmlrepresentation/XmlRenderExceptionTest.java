// SPDX-License-Identifier: Apache-2.0
package com.guicedee.modules.services.xmlrepresentation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class XmlRenderExceptionTest {
    @Test
    void preservesMessageAndCauseForEachConstructor() {
        var cause = new IllegalArgumentException("fixture cause");

        var empty = new XmlRenderException();
        assertNull(empty.getMessage());
        assertNull(empty.getCause());

        var messageOnly = new XmlRenderException("fixture message");
        assertEquals("fixture message", messageOnly.getMessage());
        assertNull(messageOnly.getCause());

        var causeOnly = new XmlRenderException(cause);
        assertEquals(cause.toString(), causeOnly.getMessage());
        assertSame(cause, causeOnly.getCause());

        var withMessageAndCause = new XmlRenderException("fixture message", cause);
        assertEquals("fixture message", withMessageAndCause.getMessage());
        assertSame(cause, withMessageAndCause.getCause());
    }

    @Test
    void respectsDisabledSuppressionAndStackTrace() {
        var cause = new IllegalArgumentException("fixture cause");
        var failure = new XmlRenderException("fixture message", cause, false, false);
        failure.addSuppressed(new IllegalStateException("suppressed fixture"));

        assertEquals("fixture message", failure.getMessage());
        assertSame(cause, failure.getCause());
        assertEquals(0, failure.getSuppressed().length);
        assertEquals(0, failure.getStackTrace().length);
    }
}
