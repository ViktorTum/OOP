package ru.nsu.tumilevich.config;

import ru.nsu.tumilevich.dsl.ConfigDsl;

import groovy.lang.Binding;
import groovy.lang.GroovyShell;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads Groovy DSL configuration from a file.
 */
public class ConfigLoader {
    /**
     * Reads and validates checker configuration.
     *
     * @param configPath path to Groovy DSL file
     * @return filled configuration object
     * @throws Exception when the file cannot be read or contains invalid DSL data
     */
    public Configuration load(Path configPath) throws Exception {
        if (!Files.exists(configPath)) {
            throw new IllegalArgumentException("Config file does not exist: " + configPath);
        }

        ConfigDsl dsl = new ConfigDsl(configPath.getParent());
        Binding binding = new Binding();
        binding.setVariable("checker", dsl);

        GroovyShell shell = new GroovyShell(ConfigLoader.class.getClassLoader(), binding);
        shell.evaluate(configPath.toFile());

        Configuration configuration = dsl.getConfiguration();
        configuration.setConfigPath(configPath);
        configuration.validate();
        return configuration;
    }
}
