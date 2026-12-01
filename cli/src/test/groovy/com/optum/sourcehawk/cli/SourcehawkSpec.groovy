package com.optum.sourcehawk.cli


import spock.lang.Unroll
import spock.lang.AutoCleanup

class SourcehawkSpec extends CliBaseSpecification {

    @AutoCleanup
    LocalConfigServer configServer

    @Unroll
    def "main: #arg"() {
        given:
        String[] args = new String[] { arg }

        when:
        Sourcehawk.main(args)

        then:
        SystemExit systemExit = thrown(SystemExit)
        systemExit.status == 0

        where:
        arg << [ "-h", "--help", "-V", "--version" ]
    }

    def "main: empty args (prints help)"() {
        when:
        Sourcehawk.main(new String[0])

        then:
        SystemExit systemExit = thrown(SystemExit)
        systemExit.status == 2
    }

    @Unroll
    def "main: unknown arg (parse error)"() {
        given:
        String[] args = new String[] { arg }

        when:
        Sourcehawk.main(args)

        then:
        SystemExit systemExit = thrown(SystemExit)
        systemExit.status == 2

        where:
        arg << [ "unknown", "-u", "--unknown" ]
    }

    @Unroll
    def "main (sub command): #commandAndArgs"() {
        given:
        configServer = new LocalConfigServer(repositoryRoot)
        def fixtureRoot = configServer.fixtureRepository()
        String[] localArgs = commandAndArgs.collect {
            it.toString() == repositoryRoot.toString() ? fixtureRoot.toString() : it
        } as String[]

        when:
        Sourcehawk.main(localArgs)

        then:
        SystemExit systemExit = thrown(SystemExit)
        systemExit.status == 0

        where:
        commandAndArgs << [
                ["help"] as String[],
                ["scan", repositoryRoot] as String[],
                ["validate-config", repositoryRoot] as String[],
                ["fix", "--dry-run", repositoryRoot] as String[],
        ]
    }

}
