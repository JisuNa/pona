package com.pona.payment.interfaces.web

import org.springframework.web.bind.WebDataBinder
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.InitBinder
import java.beans.PropertyEditorSupport

@ControllerAdvice
class DecimalNumberBinder {
    @InitBinder
    fun registerEditors(binder: WebDataBinder) {
        binder.registerCustomEditor(
            Long::class.java,
            object : PropertyEditorSupport() {
                override fun setAsText(text: String) {
                    value = text.toLong()
                }
            },
        )
    }
}
