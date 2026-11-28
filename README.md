# XMLRepresentation

Represents objects as XML using JAXB.

## Native Image

This module depends on GlassFish JAXB Runtime and Core **4.0.9**, as pinned by
the GuicedEE Jakarta BOM. Its JAR contains the reachability metadata under
`META-INF/native-image/com.guicedee.modules.representations/xml-representation/`.
The JAXB JARs retain their upstream JPMS descriptors and service providers.

The navigator entry matches the [GraalVM metadata tested against JAXB 4.0.9](https://github.com/oracle/graalvm-reachability-metadata/blob/master/metadata/org.glassfish.jaxb/jaxb-runtime/3.0.2/reachability-metadata.json).
The registrations here cover the observed JAXB method and constructor lookups
and model diagnostics. JAXB 4.0.9 constructs its property implementations directly.
The Hibernate Core wrapper owns metadata for its persistence XML model.
