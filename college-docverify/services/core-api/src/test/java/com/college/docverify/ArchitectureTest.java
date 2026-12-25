package com.college.docverify;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The module and layer rules from section 5 of the architecture document. The build fails if they are broken. */
class ArchitectureTest {

    private static final String BASE = "com.college.docverify";
       private static final List<String> MODULES =
            List.of("identity", "admission", "audit", "notification", "documents", "checklist", "consent",
                    "validation", "findings", "review", "verification", "reporting");

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages(BASE);
    }

    @Test
    void domainDoesNotDependOnApiApplicationOrInfrastructure() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage("..api..", "..application..", "..infrastructure..")
                .check(classes);
    }

    @Test
    void applicationDoesNotDependOnApiOrInfrastructure() {
        noClasses().that().resideInAPackage("..application..")
                .should().dependOnClassesThat().resideInAnyPackage("..api..", "..infrastructure..")
                .check(classes);
    }

    @Test
    void apiDoesNotDependOnInfrastructure() {
        noClasses().that().resideInAPackage("..api..")
                .should().dependOnClassesThat().resideInAPackage("..infrastructure..")
                .check(classes);
    }

    @Test
    void nothingDependsOnInfrastructureExceptItself() {
        noClasses().that().resideOutsideOfPackage("..infrastructure..")
                .should().dependOnClassesThat().resideInAPackage("..infrastructure..")
                .check(classes);
    }

    @Test
    void entitiesNeverLeakIntoTheApi() {
        noClasses().that().resideInAPackage("..api..")
                .should().dependOnClassesThat().areAnnotatedWith(jakarta.persistence.Entity.class)
                .check(classes);
    }

    @Test
    void aModuleOnlyUsesAnotherModuleThroughItsApplicationPackage() {
        for (String module : MODULES) {
            String prefix = BASE + "." + module;
            noClasses().that().resideOutsideOfPackage(prefix + "..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            prefix + ".domain..", prefix + ".infrastructure..", prefix + ".api..")
                    .because("module " + module + " may only be used through its application package")
                    .check(classes);
        }
    }

    @Test
    void commonDoesNotDependOnFeatureModules() {
        for (String module : MODULES) {
            noClasses().that().resideInAPackage(BASE + ".common..")
                    .should().dependOnClassesThat().resideInAPackage(BASE + "." + module + "..")
                    .check(classes);
        }
    }
}
