// SPDX-License-Identifier: Apache-2.0
package com.guicedee.modules.services.xmlrepresentation;

import com.guicedee.client.utils.Pair;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.JAXBIntrospector;
import jakarta.xml.bind.Marshaller;
import jakarta.xml.bind.Unmarshaller;

import javax.xml.namespace.QName;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.StringReader;
import java.io.StringWriter;

/**
 * Defines XML marshalling and unmarshalling behavior for a type.
 * <p>
 * Implementors gain default helpers that serialize the implementing instance
 * to XML or create a new instance from XML using JAXB. JAXB contexts are cached
 * in {@link XmlContexts} to avoid repeated initialization overhead.
 *
 * @param <J> the concrete type represented by this interface
 */
public interface IXmlRepresentation<J> {

    /**
     * Creates an instance of the supplied type from the provided XML string.
     * <p>
     * If JAXB does not recognize the target type as a root element, the
     * unmarshaller binds the XML to the supplied class.
     * Parser settings for external entities and DTD support are taken from
     * {@link #isResolveExternalEntities()} and {@link #isSupportDTD()}.
     *
     * @param xml  the XML document or fragment to parse
     * @param type the class to instantiate and populate
     * @return a populated instance of the requested type
     * @throws XmlRenderException if reflection, JAXB, or streaming fails
     */
    default J fromXml(String xml, Class<J> type) {
        try {
            J instance = type.getDeclaredConstructor().newInstance();
            JAXBContext context = XmlContexts.get(type);
            JAXBIntrospector introspector = context.createJAXBIntrospector();
            Unmarshaller unmarshaller = context.createUnmarshaller();
            XMLInputFactory factory = XMLInputFactory.newFactory();
            factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
            factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
            if (isSupportDTD()) {
                factory.setProperty(XMLInputFactory.SUPPORT_DTD, true);
            }
            if (isResolveExternalEntities()) {
                factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, true);
            } else {
                factory.setXMLResolver((publicId, systemId, baseUri, namespace) -> {
                    throw new XMLStreamException("External XML resources are disabled");
                });
            }
            try (StringReader sr = new StringReader(xml)) {
                XMLStreamReader streamReader = factory.createXMLStreamReader(sr);
                try {
                    if (introspector.getElementName(instance) == null) {
                        return unmarshaller.unmarshal(streamReader, type).getValue();
                    }
                    return type.cast(unmarshaller.unmarshal(streamReader));
                } finally {
                    streamReader.close();
                }
            }
        } catch (ReflectiveOperationException | IllegalArgumentException | SecurityException
                 | JAXBException | XMLStreamException e) {
            throw new XmlRenderException("Unable to unmarshal XML as " + type.getName(), e);
        }
    }

    @SuppressWarnings("unchecked")
    /**
     * Marshals this instance to XML using JAXB.
     * <p>
     * If the instance has no root element annotation, a synthetic root element
     * is created using the simple class name. Pair instances are handled by
     * building a JAXB context that includes the key and value types.
     * Output formatting and fragment handling are governed by
     * {@link #isFormattedOutput()} and {@link #isFragment()}.
     *
     * @return the serialized XML for this instance
     * @throws XmlRenderException if marshalling fails
     */
    default String toXml() {
        Object requestObject = this;
        try (StringWriter stringWriter = new StringWriter()) {
            JAXBContext context = XmlContexts.get(requestObject.getClass());
            if (requestObject instanceof Pair) {
                Pair<?, ?> p = (Pair<?, ?>) requestObject;
                Class<?> keyType = p.getKey().getClass();
                Class<?> valueType = p.getValue().getClass();
                context = JAXBContext.newInstance(requestObject.getClass(), keyType, valueType);
            }
            JAXBIntrospector introspector = context.createJAXBIntrospector();
            Marshaller marshaller = context.createMarshaller();
            if (null == introspector.getElementName(requestObject)) {

                @SuppressWarnings("rawtypes")
                JAXBElement<?> jaxbElement = new JAXBElement(
                        new QName(requestObject.getClass().getSimpleName()), requestObject.getClass(), requestObject);
                marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, isFormattedOutput());
                marshaller.setProperty(Marshaller.JAXB_FRAGMENT, isFragment());
                marshaller.marshal(jaxbElement, stringWriter);
            } else {
                marshaller.marshal(requestObject, stringWriter);
            }
            return stringWriter.toString();
        } catch (XmlRenderException e) {
            throw e;
        } catch (Exception e) {
            throw new XmlRenderException("Unable to marshal string writer from log intercepter", e);
        }
    }

    /**
     * Whether the XML parser should resolve external entities. Enable only for trusted XML.
     *
     * @return {@code true} to allow resolving external entities
     */
    default boolean isResolveExternalEntities() {
        return false;
    }

    /**
     * Whether the XML parser should support DTD processing. Enable only for trusted XML.
     *
     * @return {@code true} to allow DTD support
     */
    default boolean isSupportDTD() {
        return false;
    }

    /**
     * Whether the marshalled XML should be formatted with indentation and line breaks.
     *
     * @return {@code true} to enable formatted output
     */
    default boolean isFormattedOutput() {
        return false;
    }

    /**
     * Whether the marshaller should generate document level events.
     * <p>
     * When {@code true}, JAXB writes fragments without startDocument/endDocument
     * events and without an XML declaration.
     *
     * @return {@code true} to marshal as a fragment
     */
    default boolean isFragment() {
        return true;
    }
}
