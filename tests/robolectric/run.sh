#!/bin/bash
# run.sh <TestClass>
cd /root/robo; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
exec java -Drobolectric.offline=true -Drobolectric.dependency.dir=/root/robo/sdk -Drobolectric.logging=stderr -cp "tc:/tmp/jc:stubc:$(ls lib/*.jar|tr '\n' ':')/root/w/android.jar" org.junit.runner.JUnitCore "$@" 2>&1
