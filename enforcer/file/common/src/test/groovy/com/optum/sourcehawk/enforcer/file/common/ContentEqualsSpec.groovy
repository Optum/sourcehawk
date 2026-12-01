package com.optum.sourcehawk.enforcer.file.common

import com.optum.sourcehawk.enforcer.EnforcerResult
import com.sun.net.httpserver.HttpServer
import org.spockframework.util.IoUtil
import spock.lang.Ignore
import spock.lang.Issue
import spock.lang.Specification

import java.net.InetSocketAddress

class ContentEqualsSpec extends Specification {

    private HttpServer server

    def cleanup() {
        server?.stop(0)
    }

    private URL localContentUrl() {
        server = HttpServer.create(new InetSocketAddress('127.0.0.1', 0), 0)
        server.createContext('/file.txt') { exchange ->
            byte[] body = IoUtil.getResourceAsStream('/file.txt').bytes
            exchange.sendResponseHeaders(200, body.length)
            exchange.responseBody.withCloseable { it.write(body) }
            exchange.close()
        }
        server.start()
        new URL("http://127.0.0.1:${server.address.port}/file.txt")
    }

    def "string"() {
        expect:
        ContentEquals.string('file')
    }

    def "enforce - null input stream"() {
        when:
        ContentEquals.string("abc").enforceInternal(null)

        then:
        thrown(NullPointerException)
    }

    def "enforce (passed)"() {
        given:
        ContentEquals contentEquals = ContentEquals.string(IoUtil.getResourceAsStream('/file.txt').text)
        InputStream fileInputStream = IoUtil.getResourceAsStream('/file.txt')

        when:
        EnforcerResult result = contentEquals.enforce(fileInputStream)

        then:
        result
        result.passed
        !result.messages
    }

    def "enforce (failed)"() {
        given:
        ContentEquals contentEquals = ContentEquals.string(IoUtil.getResourceAsStream('/file.txt').text)
        InputStream fileInputStream = IoUtil.getResourceAsStream('/checksum.txt')

        when:
        EnforcerResult result = contentEquals.enforce(fileInputStream)

        then:
        result
        !result.passed
        result.messages
        result.messages[0] == "File contents do not equal that of the expected file contents"
    }

    def "enforce - URL (passed)"() {
        given:
        URL url = localContentUrl()
        ContentEquals contentEquals = ContentEquals.url(url)
        InputStream fileInputStream = IoUtil.getResourceAsStream('/file.txt')

        when:
        EnforcerResult result = contentEquals.enforce(fileInputStream)

        then:
        result
        result.passed
        !result.messages
    }

    def "enforce - URL (failed)"() {
        given:
        ContentEquals contentEquals = ContentEquals.url(localContentUrl())
        InputStream fileInputStream = IoUtil.getResourceAsStream('/checksum.txt')

        when:
        EnforcerResult result = contentEquals.enforce(fileInputStream)

        then:
        result
        !result.passed
        result.messages
        result.messages[0] == "File contents do not equal that of the expected file contents"
    }

}
