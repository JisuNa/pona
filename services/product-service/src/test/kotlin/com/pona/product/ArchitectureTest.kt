package com.pona.product

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import org.junit.jupiter.api.Test

class ArchitectureTest {

    @Test
    fun `domain은 자기 자신과 Kotlin, Java 표준에만 의존한다`() {
        classes().that().resideInAPackage("com.pona.product.domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                "com.pona.product.domain..",
                "kotlin..",
                "java..",
                "org.jetbrains.annotations..",
            )
            .check(
                ClassFileImporter()
                    .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                    .importPackages("com.pona.product"),
            )
    }

    @Test
    fun `application은 interfaces와 infrastructure에 의존하지 않는다`() = forbid("application", "interfaces", "infrastructure")

    @Test
    fun `interfaces는 infrastructure에 의존하지 않는다`() = forbid("interfaces", "infrastructure")

    @Test
    fun `infrastructure는 interfaces에 의존하지 않는다`() = forbid("infrastructure", "interfaces")

    private fun forbid(from: String, vararg to: String) {
        noClasses().that().resideInAPackage("com.pona.product.$from..")
            .should().dependOnClassesThat()
            .resideInAnyPackage(*to.map { "com.pona.product.$it.." }.toTypedArray())
            .check(
                ClassFileImporter()
                    .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                    .importPackages("com.pona.product"),
            )
    }
}
