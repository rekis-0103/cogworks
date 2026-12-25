allprojects {
    group = "me.rekis.cogworks"
    version = "0.2.0-SNAPSHOT"
}

tasks.register("deployTestServer") {
    group = "cogworks"
    description = "Builds Cogworks plugin and vanilla resource pack, then deploys them to test-server/plugins."
    dependsOn(":plugins:cogworks:jar", ":resource-pack:buildPack")

    doLast {
        val pluginsDir = layout.projectDirectory.dir("test-server/plugins").asFile
        pluginsDir.mkdirs()

        pluginsDir.listFiles { _, name -> name.startsWith("cogworks-") && name.endsWith(".jar") }
            ?.forEach { it.delete() }

        val jarTask = project(":plugins:cogworks").tasks.named<Jar>("jar").get()
        val builtJar = jarTask.archiveFile.get().asFile
        builtJar.copyTo(File(pluginsDir, builtJar.name), overwrite = true)

        val packDist = project(":resource-pack").layout.buildDirectory.dir("distributions").get().asFile
        val packDir = File(pluginsDir, "Cogworks")
        packDir.mkdirs()
        File(packDist, "cogworks-pack.zip").copyTo(File(packDir, "cogworks-pack.zip"), overwrite = true)
        File(packDist, "cogworks-pack.sha1").copyTo(File(packDir, "cogworks-pack.sha1"), overwrite = true)

        println("Deployed ${builtJar.name} and cogworks-pack.zip to ${pluginsDir.absolutePath}")
    }
}
