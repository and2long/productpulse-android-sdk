package tech.and2long.productpulse.sdk

class ProductPulseException(val status: Int, val code: String, message: String) : Exception(message)
