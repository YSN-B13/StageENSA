import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.zip.ZipFile;

class Launch {
    public static void main(String[] args) throws Exception {
        if (args.length != 2 || !java.util.Set.of("--charger-donnees-fictives", "--verifier-donnees-fictives").contains(args[1])) {
            throw new IllegalArgumentException("Usage : java scripts/demo/Launch.java stageensa.jar --charger-donnees-fictives | --verifier-donnees-fictives");
        }
        var seed = Path.of("scripts/demo/SeedDemo.java").toAbsolutePath();
        var extracted = Files.createTempDirectory("stageensa-demo-");
        int result;
        try (var zip = new ZipFile(args[0])) {
            for (var entry : zip.stream().toList()) {
                String name = entry.getName();
                if (entry.isDirectory() || !(name.startsWith("BOOT-INF/classes/") || name.startsWith("BOOT-INF/lib/"))) continue;
                Path file = extracted.resolve(name.substring("BOOT-INF/".length())).normalize();
                if (!file.startsWith(extracted)) throw new IllegalArgumentException("Chemin invalide dans le JAR");
                Files.createDirectories(file.getParent());
                try (var input = zip.getInputStream(entry)) {
                    Files.copy(input, file);
                }
            }
            var javaExecutable = Path.of(System.getProperty("java.home"), "bin", "java").toString();
            var libraries = extracted.resolve("lib");
            var classes = extracted.resolve("classes");
            String compilePath;
            try (var jars = Files.list(libraries)) {
                compilePath = classes + java.io.File.pathSeparator + jars.sorted().map(Path::toString)
                        .collect(java.util.stream.Collectors.joining(java.io.File.pathSeparator));
            }
            var compiler = javax.tools.ToolProvider.getSystemJavaCompiler();
            int compiled = compiler.run(null, null, null, "-encoding", "UTF-8", "-classpath", compilePath,
                    "-d", classes.toString(), seed.toString(),
                    seed.resolveSibling("DemoData.java").toString(), seed.resolveSibling("VerifyDemo.java").toString());
            if (compiled != 0) throw new IllegalStateException("La compilation du seed a échoué.");
            var classpath = classes + java.io.File.pathSeparator + libraries + "/*";
            result = new ProcessBuilder(javaExecutable, "-Dfile.encoding=UTF-8", "-cp", classpath, "SeedDemo", args[1])
                    .inheritIO().start().waitFor();
        } finally {
            try (var paths = Files.walk(extracted)) {
                for (var path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
            }
        }
        if (result != 0) System.exit(result);
    }
}
