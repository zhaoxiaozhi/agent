package com.example.chatagent.config;

import dev.langchain4j.skills.FileSystemSkillLoader;
import dev.langchain4j.skills.Skill;
import dev.langchain4j.skills.Skills;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Configuration
public class OrderSkillConfiguration {

    public static final String SKILL_NAME = "order-processing";
    private static final String SKILL_RESOURCE = "skills/order-processing/SKILL.md";

    @Bean
    Skill orderProcessingSkill() {
        Resource resource = new ClassPathResource(SKILL_RESOURCE);
        return FileSystemSkillLoader.loadSkill(resolveSkillDirectory(resource));
    }

    @Bean
    Skills orderProcessingSkills(Skill orderProcessingSkill) {
        return Skills.from(orderProcessingSkill);
    }

    private Path resolveSkillDirectory(Resource resource) {
        try {
            if (resource.isFile()) {
                return resource.getFile().toPath().getParent();
            }
            return extractSkillFromJar(resource);
        } catch (IOException exception) {
            throw new IllegalStateException("无法加载订单 Skill：classpath:" + SKILL_RESOURCE, exception);
        }
    }

    private Path extractSkillFromJar(Resource resource) throws IOException {
        Path temporaryRoot = Files.createTempDirectory("ai-agent-skills-");
        Path skillDirectory = Files.createDirectories(temporaryRoot.resolve(SKILL_NAME));
        Path skillFile = skillDirectory.resolve("SKILL.md");
        try (InputStream inputStream = resource.getInputStream()) {
            Files.copy(inputStream, skillFile, StandardCopyOption.REPLACE_EXISTING);
        }
        temporaryRoot.toFile().deleteOnExit();
        skillDirectory.toFile().deleteOnExit();
        skillFile.toFile().deleteOnExit();
        return skillDirectory;
    }
}
