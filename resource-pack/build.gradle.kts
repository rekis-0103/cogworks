import java.security.MessageDigest

plugins {
    base
}

val packSrcDir = layout.projectDirectory.dir("src/main/pack")
val packDistDir = layout.buildDirectory.dir("distributions")

val zipPack = tasks.register<Zip>("zipPack") {
    group = "cogworks"
    description = "Packages the vanilla resource pack into cogworks-pack.zip"
    from(packSrcDir)
    archiveFileName.set("cogworks-pack.zip")
    destinationDirectory.set(packDistDir)
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

val buildPack = tasks.register("buildPack") {
    group = "cogworks"
    description = "Builds cogworks-pack.zip and generates its SHA-1 checksum"
    dependsOn(zipPack)
    outputs.files(
        packDistDir.map { it.file("cogworks-pack.zip") },
        packDistDir.map { it.file("cogworks-pack.sha1") }
    )
    doLast {
        val zipFile = zipPack.get().archiveFile.get().asFile
        val sha1File = File(zipFile.parentFile, "cogworks-pack.sha1")
        val md = MessageDigest.getInstance("SHA-1")
        zipFile.inputStream().use { input ->
            val buf = ByteArray(8192)
            var read = input.read(buf)
            while (read != -1) {
                md.update(buf, 0, read)
                read = input.read(buf)
            }
        }
        val hash = md.digest().joinToString("") { "%02x".format(it) }
        sha1File.writeText(hash)
        println("Built ${zipFile.name} (SHA-1: $hash)")
    }
}

tasks.named("assemble") {
    dependsOn(buildPack)
}
