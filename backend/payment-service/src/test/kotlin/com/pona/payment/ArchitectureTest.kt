package com.pona.payment

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import org.junit.jupiter.api.Test

class ArchitectureTest {

    @Test
    fun `domain은 자기 자신과 Kotlin, Java 표준에만 의존한다`() {
        classes().that().resideInAPackage("com.pona.payment.domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                "com.pona.payment.domain..",
                "kotlin..",
                "java..",
                "org.jetbrains.annotations..",
            )
            .check(
                ClassFileImporter()
                    .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                    .importPackages("com.pona.payment"),
            )
    }

    @Test
    fun `application은 interfaces와 infrastructure에 의존하지 않는다`() =
        forbid("application", "interfaces", "infrastructure", allowEmpty = true)

    @Test
    fun `interfaces는 infrastructure에 의존하지 않는다`() = forbid("interfaces", "infrastructure")

    @Test
    fun `infrastructure는 interfaces에 의존하지 않는다`() =
        forbid("infrastructure", "interfaces", allowEmpty = true)

    private fun forbid(from: String, vararg to: String, allowEmpty: Boolean = false) {
        noClasses().that().resideInAPackage("com.pona.payment.$from..")
            .should().dependOnClassesThat()
            .resideInAnyPackage(*to.map { "com.pona.payment.$it.." }.toTypedArray())
            .allowEmptyShould(allowEmpty)
            .check(
                ClassFileImporter()
                    .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                    .importPackages("com.pona.payment"),
            )
    }
}
