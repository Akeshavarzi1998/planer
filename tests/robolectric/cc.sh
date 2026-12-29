cd /root/robo; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
java -jar ~/pl/tools/ecj-3.40.0.jar -1.8 -nowarn -proc:none -encoding UTF-8 -classpath "/tmp/jc:$HOME/w/android.jar:$(ls lib/*.jar|tr '\n' ':')" -d tc t/*.java
