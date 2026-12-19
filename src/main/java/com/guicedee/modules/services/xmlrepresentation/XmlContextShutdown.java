// SPDX-License-Identifier: Apache-2.0
package com.guicedee.modules.services.xmlrepresentation;

import com.guicedee.client.services.lifecycle.IGuicePreDestroy;

/** Releases JAXB contexts and their associated types at the end of the lifecycle. */
public final class XmlContextShutdown implements IGuicePreDestroy<XmlContextShutdown> {
    @Override
    public void onDestroy() {
        XmlContexts.clear();
    }

    @Override
    public Integer shutdownSortOrder() {
        return Integer.MAX_VALUE;
    }
}
