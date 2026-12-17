plugins {
    id ("java-library")
    id ("cern.devops.cbng.dependency")
    id("cern.devops.cbng.publication")
    id("cern.devops.cbng.project")
}

repositories {
    mavenCentral()
}

dependencies {
    implementation ("cern.japc:japc:PRO")
    implementation ("cern.japc:japc-ext-cmwrda3:PRO")
    implementation ("cern.japc:japc-value:PRO")
    implementation ("cern.japc:japc-ext-remote:PRO")
    implementation ("cern.japc:japc-json:PRO")
    implementation("tools.jackson.core:jackson-databind:PRO")
    // Pinned: CBNG has no PRO alias for it; keep in step with jackson-databind.
    implementation("tools.jackson.dataformat:jackson-dataformat-cbor:3.2.2")
    implementation("com.fasterxml.jackson.core:jackson-annotations:PRO")
    implementation ("cern.cmw:cmw-data:PRO")
    implementation("org.apache.commons:commons-lang3:PRO")
    implementation("jakarta.servlet:jakarta.servlet-api:PRO")
    implementation ("com.google.code.gson:gson:PRO")
    implementation("cern.rade.services:common:PRO")


    testImplementation(platform("org.junit:junit-bom:PRO"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks.named<Jar>("jar") {
    val jarName = project.findProperty("jarName")
    if(jarName!=null){
        archiveFileName.set(jarName as String)
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21

    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))

    }
    withJavadocJar()
    withSourcesJar()
}

tasks.withType<JavaCompile> {
    options.compilerArgs.add("-Xlint:deprecation")
}
