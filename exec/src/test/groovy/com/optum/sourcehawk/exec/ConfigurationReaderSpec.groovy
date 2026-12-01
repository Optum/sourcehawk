package com.optum.sourcehawk.exec

import com.optum.sourcehawk.core.configuration.SourcehawkConfiguration
import org.spockframework.util.IoUtil
import spock.lang.AutoCleanup

class ConfigurationReaderSpec extends FileBaseSpecification {

    @AutoCleanup
    LocalConfigServer configServer

    def "readConfiguration - found"() {
        given:
        configServer = new LocalConfigServer(repositoryRoot)
        def fixtureRoot = configServer.fixtureRepository(repositoryRoot)
        String configurationFileLocation = "sourcehawk.yml"

        when:
        Optional<SourcehawkConfiguration> sourcehawkConfigurationOptional = ConfigurationReader.readConfiguration(fixtureRoot, configurationFileLocation)

        then:
        sourcehawkConfigurationOptional
        sourcehawkConfigurationOptional.isPresent()
    }

    def "obtainInputStream - URL configuration file"() {
        given:
        configServer = new LocalConfigServer(repositoryRoot)
        String configurationFileLocation = configServer.url()

        when:
        InputStream inputStream = ConfigurationReader.obtainInputStream(repositoryRoot, configurationFileLocation).get()

        then:
        inputStream
        inputStream.text.contains('config-locations:')
    }

    def "obtainInputStream - absolute file"() {
        given:
        String configurationFileLocation = repositoryRoot.resolve("sourcehawk.yml").toAbsolutePath().toString()

        when:
        InputStream inputStream = ConfigurationReader.obtainInputStream(repositoryRoot, configurationFileLocation).get()

        then:
        inputStream.class.name == 'sun.nio.ch.ChannelInputStream'
    }

    def "obtainInputStream - relative file"() {
        given:
        String configurationFileLocation = "sourcehawk.yml"

        when:
        InputStream inputStream = ConfigurationReader.obtainInputStream(repositoryRoot, configurationFileLocation).get()

        then:
        inputStream
        inputStream.class.name == 'sun.nio.ch.ChannelInputStream'
    }

    def "merge"() {
        given:
        LinkedHashSet set = [] as LinkedHashSet
        set << ConfigurationReader.parseConfiguration(testResourcesRoot.resolve("sourcehawk-simple.yml"))
        set << ConfigurationReader.parseConfiguration(testResourcesRoot.resolve("sourcehawk-simple2.yml"))

        when:
        SourcehawkConfiguration configuration = ConfigurationReader.merge(set)

        then:
        configuration.fileProtocols.size() == 4
    }

    def "merge - dupes"() {
        given:
        LinkedHashSet set = [] as LinkedHashSet
        set << ConfigurationReader.parseConfiguration(testResourcesRoot.resolve("sourcehawk-simple.yml"))
        set << ConfigurationReader.parseConfiguration(testResourcesRoot.resolve("sourcehawk-simple2.yml"))
        set << ConfigurationReader.parseConfiguration(testResourcesRoot.resolve("sourcehawk-simple3.yml"))
        set << ConfigurationReader.parseConfiguration(testResourcesRoot.resolve("sourcehawk-simple3.yml"))

        when:
        SourcehawkConfiguration configuration = ConfigurationReader.merge(set)

        then:
        configuration.fileProtocols.size() == 4

        and:
        configuration.fileProtocols.find{ it.name == "Readme Config"}
        configuration.fileProtocols.find{ it.name == "Lombok"}
        configuration.fileProtocols.find{ it.name == "Lombok Different"}
        configuration.fileProtocols.find{ it.name == "Gitignore Config"}

        configuration.fileProtocols.find{ it.name == "Readme Config"}.enforcers.size() == 0
        configuration.fileProtocols.find{ it.name == "Lombok"}.enforcers.size() == 2
        configuration.fileProtocols.find{ it.name == "Lombok Different"}.enforcers.size() == 2
        configuration.fileProtocols.find{ it.name == "Gitignore Config"}.enforcers.size() == 0
    }

    def "merge - null"() {
        given:
        LinkedHashSet set = [] as LinkedHashSet
        set << ConfigurationReader.parseConfiguration(testResourcesRoot.resolve("sourcehawk-simple.yml"))
        set << null

        when:
        SourcehawkConfiguration configuration = ConfigurationReader.merge(set)

        then:
        configuration.fileProtocols.size() == 2
    }

    def "merge - empty set"() {
        when:
        SourcehawkConfiguration configuration = ConfigurationReader.merge([] as Set)

        then:
        configuration
        !configuration.fileProtocols
        !configuration.configLocations
    }

    def "deserialize - exception"() {
        given:
        InputStream inputStream = IoUtil.getResourceAsStream("/sourcehawk-simple.yml")
        inputStream.close()

        when:
        Optional<SourcehawkConfiguration> configuration = ConfigurationReader.deserialize(inputStream)

        then:
        !configuration
        !configuration.isPresent()
    }

}
