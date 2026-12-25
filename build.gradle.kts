allprojects {
    group = "com.cogworks"
    version = "0.1.0-SNAPSHOT"
}

tasks.register("deployTestServer") {
    group = "cogworks"
    description = "Builds plugin and resource pack, then deploys them to test-server/plugins."
    dependsOn(":cogworks-plugin:jar", ":cogworks-resourcepack:buildPack")

    doLast {
        val pluginsDir = layout.projectDirectory.dir("test-server/plugins").asFile
        pluginsDir.mkdirs()

        // Remove old Cogworks jars
        pluginsDir.listFiles { _, name -> name.startsWith("cogworks-plugin-") && name.endsWith(".jar") }
            ?.forEach { it.delete() }

        val jarTask = project(":cogworks-plugin").tasks.named<Jar>("jar").get()
        val builtJar = jarTask.archiveFile.get().asFile
        builtJar.copyTo(File(pluginsDir, builtJar.name), overwrite = true)

        val packZip = project(":cogworks-resourcepack").layout.buildDirectory.file("distributions/cogworks-pack.zip").get().asFile
        val packDir = File(pluginsDir, "Cogworks")
        packDir.mkdirs()
        packZip.copyTo(File(packDir, "cogworks-pack.zip"), overwrite = true)

        println("Deployed ${builtJar.name} and cogworks-pack.zip to ${pluginsDir.absolutePath}")
    }
}
