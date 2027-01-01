import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarFile;

/**
 * Has Java check the code of every class in the jars of a folder, without running any of it. Shrinking can produce
 * code that Java refuses, which otherwise only shows when the app gets there.
 *
 *   java VerifyClasses.java folder-with-jars
 */
public class VerifyClasses {
    public static void main(String[] args) throws Exception {
        List<URL> jars = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (File file : new File(args[0]).listFiles((folder, name) -> name.endsWith(".jar"))) {
            jars.add(file.toURI().toURL());
            try (JarFile jar = new JarFile(file)) {
                jar.stream().map(entry -> entry.getName())
                    .filter(name -> name.endsWith(".class") && !name.startsWith("META-INF/") && !name.endsWith("module-info.class"))
                    .forEach(name -> names.add(name.substring(0, name.length() - 6).replace('/', '.')));
            }
        }
        int broken = 0;
        int incomplete = 0;
        try (URLClassLoader loader = new URLClassLoader(jars.toArray(new URL[0]), ClassLoader.getPlatformClassLoader())) {
            for (String name : names) {
                try {
                    // Asking for its methods makes Java check the class, but not start it.
                    Class.forName(name, false, loader).getDeclaredMethods();
                } catch (NoClassDefFoundError | ClassNotFoundException e) {
                    // Support for a library that the app doesn't have.
                    incomplete++;
                } catch (LinkageError e) {
                    broken++;
                    System.err.println(name + ": " + e.toString().lines().limit(3).toList());
                }
            }
        }
        System.out.println(names.size() + " classes, " + broken + " broken, " + incomplete + " for libraries that aren't there");
        if (names.isEmpty() || broken > 0) System.exit(1);
    }
}
