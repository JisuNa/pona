package com.pona.member

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import com.tngtech.archunit.library.Architectures.layeredArchitecture
import kotlin.test.Test

class ArchitectureTest {

    private val classes = ClassFileImporter()
        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
        .importPackages("com.pona.member")

    @Test
    fun `진입점 외 모든 클래스는 domain, application, infrastructure 중 하나에 있다`() {
        classes().that().resideOutsideOfPackages(
            "com.pona.member.domain..",
            "com.pona.member.application..",
            "com.pona.member.infrastructure..",
        )
            .should().haveNameMatching("""com\.pona\.member\.MemberServiceApplication(Kt)?""")
            .check(classes)
    }

    @Test
    fun `infrastructure - application - domain 방향으로만 의존한다`() {
        layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .withOptionalLayers(true)
            .layer("Domain").definedBy("com.pona.member.domain..")
            .layer("Application").definedBy("com.pona.member.application..")
            .layer("Infrastructure").definedBy("com.pona.member.infrastructure..")
            .whereLayer("Infrastructure").mayNotBeAccessedByAnyLayer()
            .whereLayer("Application").mayOnlyBeAccessedByLayers("Infrastructure")
            .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Infrastructure")
            .check(classes)
    }

    @Test
    fun `domain은 자기 자신과 Kotlin, Java 표준에만 의존한다`() {
        classes().that().resideInAPackage("com.pona.member.domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                "com.pona.member.domain..",
                "kotlin..",
                "java..",
                "org.jetbrains.annotations..", // 컴파일러가 넣는 @NotNull 등
            )
            .allowEmptyShould(true)
            .check(classes)
    }

    @Test
    fun `Mapper 클래스를 두지 않는다`() {
        noClasses().should().haveSimpleNameContaining("Mapper")
            .orShould().dependOnClassesThat().resideInAPackage("org.mapstruct..")
            .check(classes)
    }
}
