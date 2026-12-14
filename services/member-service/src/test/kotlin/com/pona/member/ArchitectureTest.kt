package com.pona.member

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import org.junit.jupiter.api.Test

class ArchitectureTest {

    @Test
    fun `domain은 자기 자신과 Kotlin, Java 표준에만 의존한다`() {
        classes().that().resideInAPackage("com.pona.member.domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                "com.pona.member.domain..",
                "kotlin..",
                "java..",
                "org.jetbrains.annotations..", // 컴파일러가 넣는 @NotNull 등
            )
            .check(
                ClassFileImporter()
                    .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                    .importPackages("com.pona.member"),
            )
    }
}
