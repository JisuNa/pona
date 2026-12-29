package com.pona.order.interfaces.web

import org.springframework.web.bind.WebDataBinder
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.InitBinder
import java.beans.PropertyEditorSupport

@ControllerAdvice
class DecimalNumberBinder {
    @InitBinder
    fun registerEditors(binder: WebDataBinder) {
        binder.registerCustomEditor(Long::class.java, decimalEditor(String::toLong))
        binder.registerCustomEditor(Int::class.java, decimalEditor(String::toInt))
    }

    private fun decimalEditor(parse: (String) -> Number) = object : PropertyEditorSupport() {
        override fun setAsText(text: String) {
            value = parse(text)
        }
    }
}
