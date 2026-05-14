// Copyright 2025 MicroEJ Corp. All rights reserved.
// Use of this source code is governed by a BSD-style license that can be found with this software.

import com.microej.gradle.tasks.BuildExecutableTask
import com.microej.gradle.plugins.TestTarget
import java.util.*

plugins {
    alias(libs.plugins.microej.application)
}

group = "com.microej.app"

version = "1.0.0"

microej {
    // applicationEntryPoint = "com.kimbal.app.DisplaySapp"

    // Uncomment to use "prod" architecture when using a VEE Port (defaults to "eval")
    // architectureUsage = "prod"
}

dependencies {
    implementation("ej.api:edc:1.3.7")
    implementation("ej.api:kf:1.7.0")
    //implementation("ej.api:fs:2.1.1")
    //implementation(libs.ej.storage.fs)

    implementation("ej.library.eclasspath:logging:1.2.1")
    implementation("ej.library.runtime:service:1.2.0")
    //implementation("ej.library.iot:cbor:1.2.0")

    // import the kernel-services
    //implementation(project(":app:shared-interface"))
    //implementation(project(":vee:kimos-services"))

    // Kernel dependency
    microejVee(project(":vee:kernel"))
}
tasks.register<Exec>("installFeature") {
    group="appconnect"
    dependsOn(tasks.buildFeature)

    // Locate KF metadata
    val featureProperties = Properties()
    val resourcesDir = project.layout.projectDirectory.dir("src/main/resources").asFile
    if(resourcesDir.exists()) {
        featureProperties.apply {
            resourcesDir.listFiles { file -> file.extension == "kf" }
                ?.firstOrNull()
                ?.inputStream()?.use {
                    load(it)
                }
        }
    }
    if(featureProperties.isEmpty) {
        val featureResourceDir = project.tasks.getByName("generateApplicationWrapper")
            .outputs.files.filter {
                it.isDirectory && it.name == "feature-resources"
            }.singleFile
        featureProperties.apply {
            featureResourceDir.listFiles { file -> file.extension == "kf" }
                ?.firstOrNull()
                ?.inputStream()?.use {
                    load(it)
                }
        }
    }
    val appName = featureProperties.getProperty("name") ?: error("Can't load feature name from kf")

    val port = providers.systemProperty("appconnect.serial.port").get()
    val baudrate = providers.systemProperty("appconnect.serial.baudrate").get()

    var scriptPath: String? = layout.buildDirectory.file("vee/scripts/deploy-app-serial.py").get().toString()
    var featurePath = layout.buildDirectory.file("application/feature/application.fo").get().toString()

    commandLine("python", scriptPath, featurePath, port, "--baudrate", baudrate, "--name", appName, "--force", "--start")
}