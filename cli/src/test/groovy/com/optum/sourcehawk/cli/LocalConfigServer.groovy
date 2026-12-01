package com.optum.sourcehawk.cli

import com.sun.net.httpserver.HttpServer

import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

/** Serves the checked-in parent configuration without depending on GitHub. */
class LocalConfigServer implements AutoCloseable {

    private final HttpServer server
    private Path temporaryConfiguration
    private Path temporaryRepository
    private final Path repositoryRoot

    LocalConfigServer(Path repositoryRoot) {
        this.repositoryRoot = repositoryRoot
        Path fixtureRoot = repositoryRoot.resolve('.test/remote-config')
        server = HttpServer.create(new InetSocketAddress('127.0.0.1', 0), 0)
        server.createContext('/') { exchange ->
            String name = exchange.requestURI.path.substring(1)
            Path fixture = fixtureRoot.resolve(name).normalize()
            if (!fixture.parent.equals(fixtureRoot) || !Files.isRegularFile(fixture)) {
                exchange.sendResponseHeaders(404, -1)
                exchange.close()
                return
            }
            byte[] body = Files.readString(fixture)
                    .replace('PORT', Integer.toString(server.address.port))
                    .getBytes(StandardCharsets.UTF_8)
            exchange.responseHeaders.set('Content-Type', 'text/yaml')
            exchange.sendResponseHeaders(200, body.length)
            exchange.responseBody.withCloseable { it.write(body) }
            exchange.close()
        }
        server.start()
    }

    String url(String name = 'config.yml') {
        "http://127.0.0.1:${server.address.port}/${name}"
    }

    Path localConfiguration() {
        temporaryConfiguration = Files.createTempFile('sourcehawk-config-', '.yml')
        Files.writeString(temporaryConfiguration, "config-locations:\n  - ${url()}\n")
        temporaryConfiguration
    }

    Path fixtureRepository() {
        temporaryRepository = Files.createTempDirectory('sourcehawk-cli-config-')
        for (String name : ['pom.xml', 'lombok.config', 'NOTICE.txt',
                            '.mvn/wrapper/maven-wrapper.properties',
                            '.mvn/wrapper/maven-wrapper.jar']) {
            Path target = temporaryRepository.resolve(name)
            Files.createDirectories(target.parent)
            Files.copy(repositoryRoot.resolve(name), target)
        }
        Files.writeString(temporaryRepository.resolve('sourcehawk.yml'),
                "config-locations:\n  - ${url()}\n")
        temporaryRepository
    }

    @Override
    void close() {
        server.stop(0)
        if (temporaryConfiguration != null) Files.deleteIfExists(temporaryConfiguration)
        if (temporaryRepository != null) {
            Files.walk(temporaryRepository).withCloseable { paths ->
                paths.sorted(Comparator.reverseOrder()).forEach { Files.delete(it) }
            }
        }
    }
}
