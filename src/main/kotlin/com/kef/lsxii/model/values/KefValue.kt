package com.kef.lsxii.model.values

import kotlinx.serialization.json.*

/**
 * Represents a typed value from the KEF API.
 *
 * The KEF API wraps all values in typed containers like:
 * - `{"type": "string_", "string_": "value"}`
 * - `{"type": "i32_", "i32_": 42}`
 * - `{"type": "i16_", "i16_": 30}`
 * - `{"type": "bool_", "bool_": true}`
 * - `{"type": "kefSomeEnum", "kefSomeEnum": "enumValue"}`
 */
sealed class KefValue {

    /** String value wrapper. */
    data class StringValue(val value: String) : KefValue() {
        override fun toJson(): JsonObject = buildJsonObject {
            put("type", "string_")
            put("string_", value)
        }
    }

    /** 32-bit integer value wrapper. */
    data class Int32Value(val value: Int) : KefValue() {
        override fun toJson(): JsonObject = buildJsonObject {
            put("type", "i32_")
            put("i32_", value)
        }
    }

    /** 64-bit integer value wrapper (used for playback position in ms). */
    data class Int64Value(val value: Long) : KefValue() {
        override fun toJson(): JsonObject = buildJsonObject {
            put("type", "i64_")
            put("i64_", value)
        }
    }

    /** 16-bit integer value wrapper. */
    data class Int16Value(val value: Int) : KefValue() {
        override fun toJson(): JsonObject = buildJsonObject {
            put("type", "i16_")
            put("i16_", value)
        }
    }

    /** Boolean value wrapper. */
    data class BoolValue(val value: Boolean) : KefValue() {
        override fun toJson(): JsonObject = buildJsonObject {
            put("type", "bool_")
            put("bool_", value)
        }
    }

    /** 64-bit floating-point value wrapper (used by DSP v2 settings like trebleAmount, frequencies). */
    data class DoubleValue(val value: Double) : KefValue() {
        override fun toJson(): JsonObject = buildJsonObject {
            put("type", "double_")
            put("double_", value)
        }
    }

    /**
     * KEF-specific enum value wrapper.
     * The type field is the enum type name (e.g., "kefPhysicalSource"),
     * and the value is the enum variant (e.g., "wifi").
     */
    data class KefEnumValue(val enumType: String, val enumValue: String) : KefValue() {
        override fun toJson(): JsonObject = buildJsonObject {
            put("type", enumType)
            put(enumType, enumValue)
        }
    }

    /** Represents a null value from the API. */
    data object NullValue : KefValue() {
        override fun toJson(): JsonObject = buildJsonObject { }
    }

    /** Serialize this value to a JSON object suitable for the KEF API. */
    abstract fun toJson(): JsonObject

    companion object {
        /**
         * Parse a [JsonElement] from the KEF API into a typed [KefValue].
         *
         * @param element The JSON element to parse (may be null, a JsonObject, etc.)
         * @return The parsed [KefValue], or [NullValue] if the element is null.
         */
        fun fromJson(element: JsonElement): KefValue {
            if (element is JsonNull) return NullValue

            val obj = element.jsonObject
            val type = obj["type"]?.jsonPrimitive?.content
                ?: return NullValue

            return when (type) {
                "string_" -> StringValue(obj["string_"]!!.jsonPrimitive.content)
                "i32_" -> Int32Value(obj["i32_"]!!.jsonPrimitive.int)
                "i64_" -> Int64Value(obj["i64_"]!!.jsonPrimitive.long)
                "i16_" -> Int16Value(obj["i16_"]!!.jsonPrimitive.int)
                "bool_" -> BoolValue(obj["bool_"]!!.jsonPrimitive.boolean)
                "double_" -> DoubleValue(obj["double_"]!!.jsonPrimitive.double)
                else -> {
                    // KEF enum types: the type name is also the key for the value
                    val enumValue = obj[type]?.jsonPrimitive?.content
                        ?: return NullValue
                    KefEnumValue(type, enumValue)
                }
            }
        }

        /** Create a KEF enum value for a specific enum type. */
        fun kefEnum(enumType: String, enumValue: String): KefEnumValue =
            KefEnumValue(enumType, enumValue)

        /** Create a string value. */
        fun string(value: String): StringValue = StringValue(value)

        /** Create a 32-bit integer value. */
        fun int32(value: Int): Int32Value = Int32Value(value)

        /** Create a 16-bit integer value. */
        fun int16(value: Int): Int16Value = Int16Value(value)

        /** Create a boolean value. */
        fun bool(value: Boolean): BoolValue = BoolValue(value)

        /** Create a double value. */
        fun double(value: Double): DoubleValue = DoubleValue(value)
    }
}
