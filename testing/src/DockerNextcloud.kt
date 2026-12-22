package com.dshatz.nextnote.testing

import com.dshatz.nextcloud.Credentials
import com.dshatz.nextcloud.ServerUrl
import java.net.HttpURLConnection
import java.net.URI
import java.util.UUID
import java.util.concurrent.TimeUnit

class DockerNextcloud private constructor(private val container: String, val server: ServerUrl) : AutoCloseable {

    val adminLogin = ADMIN_USER

    fun createAppPassword(): String =
        docker("exec", "-u", "www-data", container, "php", "occ", "user:auth-tokens:add", ADMIN_USER)
            .lines().last { it.isNotBlank() }.trim()

    fun credentials(): Credentials = Credentials(server, ADMIN_USER, createAppPassword())

    fun approveLogin(loginUrl: String, appPassword: String) {
        val loginToken = loginUrl.substringAfterLast('/')
        val result = docker(
            "exec", "-u", "www-data", container, "php", "-r",
            """
            require "/var/www/html/lib/base.php";
            ${'$'}service = \OC::${'$'}server->get(\OC\Core\Service\LoginFlowV2Service::class);
            echo ${'$'}service->flowDoneWithAppPassword(${'$'}argv[1], ${'$'}argv[2], ${'$'}argv[3], ${'$'}argv[4]) ? "ok" : "failed";
            """.trimIndent(),
            "--", loginToken, server.value, ADMIN_USER, appPassword,
        )
        check(result.trim().endsWith("ok")) { "Login approval failed: $result" }
    }

    override fun close() {
        runCatching { docker("rm", "-f", container) }
    }

    companion object {
        private const val IMAGE = "nextcloud:35"
        private const val ADMIN_USER = "admin"
        private const val ADMIN_PASSWORD = "admin-pass-123"

        val shared: DockerNextcloud by lazy {
            start().also { Runtime.getRuntime().addShutdownHook(Thread { it.close() }) }
        }

        private fun start(): DockerNextcloud {
            val name = "nextnote-it-${UUID.randomUUID().toString().take(8)}"
            docker(
                "run", "-d", "--rm", "--name", name, "-p", "127.0.0.1::80",
                "-e", "SQLITE_DATABASE=nc",
                "-e", "NEXTCLOUD_ADMIN_USER=$ADMIN_USER",
                "-e", "NEXTCLOUD_ADMIN_PASSWORD=$ADMIN_PASSWORD",
                IMAGE,
            )
            val instance = try {
                val port = docker("port", name, "80/tcp").lines().first().substringAfterLast(':').trim()
                DockerNextcloud(name, ServerUrl.parse("http://127.0.0.1:$port"))
            } catch (error: Throwable) {
                runCatching { docker("rm", "-f", name) }
                throw error
            }
            try {
                instance.awaitInstalled()
                docker("exec", "-u", "www-data", name, "php", "occ", "app:install", "notes")
            } catch (error: Throwable) {
                instance.close()
                throw error
            }
            return instance
        }

        private fun DockerNextcloud.awaitInstalled() {
            val deadline = System.nanoTime() + TimeUnit.MINUTES.toNanos(5)
            while (System.nanoTime() < deadline) {
                if (isInstalled()) return
                Thread.sleep(2_000)
            }
            error("Nextcloud did not become ready in time")
        }

        private fun DockerNextcloud.isInstalled(): Boolean = runCatching {
            val connection = URI("${server.value}/status.php").toURL().openConnection() as HttpURLConnection
            connection.inputStream.bufferedReader().readText().contains("\"installed\":true")
        }.getOrDefault(false)

        private fun docker(vararg args: String): String {
            val process = ProcessBuilder("docker", *args).redirectErrorStream(false).start()
            val stdout = process.inputStream.bufferedReader().readText()
            val stderr = process.errorStream.bufferedReader().readText()
            check(process.waitFor() == 0) { "docker ${args.first()} failed: $stderr" }
            return stdout
        }
    }
}
