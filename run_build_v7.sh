#!/bin/bash
cd ~/workspace/photon-bmp-fix
export JAVA_HOME=~/android/jdk PATH=~/android/jdk/bin:$PATH GRADLE_USER_HOME=/home/hatch/.gradle
export JAVA_TOOL_OPTIONS="-Djava.net.preferIPv6Addresses=true -Djavax.net.ssl.trustStore=/home/hatch/android/cacerts.jks -Djavax.net.ssl.trustStorePassword=changeit"
~/.gradle/wrapper/dists/gradle-9.3.1-bin/23ovyewtku6u96viwx3xl3oks/gradle-9.3.1/bin/gradle :app:assembleRelease --console=plain --no-configuration-cache -Dorg.gradle.jvmargs="-Xmx2g -XX:MaxMetaspaceSize=768m -Dfile.encoding=UTF-8" > build_v7.log 2>&1
echo "EXIT=$?" >> build_v7.log
