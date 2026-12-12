package com.apps.englishteach;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

import java.util.Set;
import java.util.stream.Collectors;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ModularMonolithArchitectureTests {

    private static final JavaClasses MAIN_CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.apps.englishteach");

    @Test
    void modulesAreAcyclicAndOnlyExposeNamedInterfaces() {
        ApplicationModules modules = ApplicationModules.of(
                EnglishTeachApplication.class, new ImportOption.DoNotIncludeTests());

        modules.verify();

        Set<String> moduleNames = modules.stream()
                .map(module -> module.getBasePackage().getLocalName())
                .collect(Collectors.toSet());
        assertEquals(Set.of("learner", "question", "practice", "evaluation", "progress"), moduleNames);
    }

    @Test
    void domainDoesNotDependOnFrameworksOrOtherLayers() {
        ArchRule rule = classes()
                .that().resideInAPackage("..domain..")
                .and().doNotHaveSimpleName("package-info")
                .should().onlyDependOnClassesThat()
                .resideInAnyPackage("java..", "com.apps.englishteach..domain..");

        rule.check(MAIN_CLASSES);
    }

    @Test
    void applicationDoesNotDependOnInboundOrOutboundAdapters() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..application..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("..web..", "..infrastructure..", "..adapter..");

        rule.check(MAIN_CLASSES);
    }
}
