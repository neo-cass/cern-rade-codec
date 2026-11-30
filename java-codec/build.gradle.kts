plugins {
    id ("java-library")
    id ("cern.devops.cbng.dependency")
    id("cern.devops.cbng.publication")
    id("cern.devops.cbng.project")
}

configurations.configureEach {
    resolutionStrategy.cacheChangingModulesFor(0, "seconds")
}

repositories {
    mavenCentral()
    // CERN LS3 baseline (Java 21, Spring 7) snapshots
    maven { url = uri("https://acc-repo-prod.cern.ch/repository/baseline") }
}

dependencies {
    implementation ("cern.japc:japc:9.0.1-SNAPSHOT")
    implementation ("cern.japc:japc-ext-cmwrda3:9.0.1-SNAPSHOT")
    implementation ("cern.japc:japc-value:9.0.1-SNAPSHOT")
    implementation ("cern.japc:japc-ext-remote:9.0.1-SNAPSHOT")
    implementation ("cern.japc:japc-json:9.0.1-SNAPSHOT")
    implementation("tools.jackson.core:jackson-databind:3.2.2")
    implementation("com.fasterxml.jackson.core:jackson-annotations:2.22")
    implementation ("cern.cmw:cmw-data:11.0.0-SNAPSHOT")
    implementation("org.apache.commons:commons-lang3:3.20.0")
    implementation("jakarta.servlet:jakarta.servlet-api:6.1.0")
    implementation ("com.google.code.gson:gson:2.13.2")
    implementation("cern.rade.services:common:1.1.0")


    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}


//    implementation(files("/Users/ncass/workspace/common/build/libs/common-test.jar"))
//    implementation(files("C:\\Users\\ncass\\workspace\\common\\build\\libs\\common-test.jar"))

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
