package edu.jhu.cobra.commons.value.serializer

import edu.jhu.cobra.commons.value.IValue

// Design: docs/design-serializer.md#ivalserializermaterial--any

/**
 * Signals that serialized material is malformed and cannot be deserialized into an [IValue].
 *
 * Raised by every [IValSerializer.deserialize] implementation for any defect in the material:
 * unknown type tags, truncated payloads, invalid size or count prefixes, unparsable numbers,
 * and empty or exhausted material. Extends [IllegalArgumentException], so a catch of that type
 * also catches it.
 *
 * @param message Description of the format defect, including decoding context.
 * @param cause The underlying decoding failure, when one exists.
 */
public class ValFormatException(
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message, cause)

/**
 * Serializes [IValue] instances to a material format and deserializes them back.
 *
 * @param Material The type of the serialized form.
 */
public interface IValSerializer<Material : Any> {
    /**
     * Serializes an [IValue] instance into the specified material format.
     *
     * This method converts a structured value into a format suitable for storage, transmission, or processing
     * outside the immediate system.
     *
     * @param value The [IValue] instance to serialize.
     * @return The serialized material as an instance of [Material].
     */
    public fun serialize(value: IValue): Material

    /**
     * Deserializes material of type [Material] into an [IValue] instance.
     *
     * This method reconstructs an [IValue] from a material format, enabling the system to regain a
     * structured representation of the value for internal processing or manipulation.
     *
     * @param material The material from which the value is to be deserialized.
     * @return The deserialized [IValue] instance.
     * @throws ValFormatException If the material is malformed.
     */
    public fun deserialize(material: Material): IValue
}
