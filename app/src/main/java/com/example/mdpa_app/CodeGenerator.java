package com.example.mdpa_app;

import java.util.ArrayList;
import java.util.List;

// Turns one class of the diagram into C++, C#, Python or JavaScript code.
// Types in the diagram are written the Java way (String, boolean, int ...)
// and are converted for the chosen language.
final class CodeGenerator {

    private CodeGenerator() {
    }

    static final String[] LANGUAGES = {"Java", "C++", "C#", "Python", "JavaScript"};

    static String extensionOf(String language) {
        switch (language) {
            case "C++":
                return ".h";
            case "C#":
                return ".cs";
            case "Python":
                return ".py";
            case "JavaScript":
                return ".js";
            default:
                return ".java";
        }
    }

    // fields are {type, name}; methods are {returnType, name, "type a, type b"}
    static String generate(String language, String name, String parent,
                           List<String[]> inherited, List<String[]> own,
                           List<String[]> methods, boolean hasChildren) {
        switch (language) {
            case "C++":
                return cpp(name, parent, inherited, own, methods, hasChildren);
            case "C#":
                return csharp(name, parent, inherited, own, methods);
            case "Python":
                return python(name, parent, inherited, own, methods);
            case "JavaScript":
                return javascript(name, parent, inherited, own, methods);
            default:
                return "";
        }
    }

    // ------------------------------------------------------------------
    // C++
    // ------------------------------------------------------------------

    private static String cpp(String name, String parent, List<String[]> inherited,
                              List<String[]> own, List<String[]> methods, boolean hasChildren) {
        StringBuilder sb = new StringBuilder();
        sb.append("#pragma once\n#include <string>\n#include <vector>\n\n");
        sb.append("class ").append(name);
        if (parent != null) sb.append(" : public ").append(parent);
        sb.append(" {\n");

        if (!own.isEmpty()) {
            sb.append("private:\n");
            for (String[] f : own) {
                sb.append("    ").append(type("C++", f[0])).append(" ").append(f[1]).append(";\n");
            }
            sb.append("\n");
        }

        sb.append("public:\n");

        if (!inherited.isEmpty() || !own.isEmpty()) {
            sb.append("    ").append(name).append("(");
            appendTyped(sb, "C++", inherited, own);
            sb.append(")");

            List<String> init = new ArrayList<>();
            if (parent != null && !inherited.isEmpty()) {
                init.add(parent + "(" + names(inherited) + ")");
            }
            for (String[] f : own) init.add(f[1] + "(" + f[1] + ")");
            if (!init.isEmpty()) sb.append("\n        : ").append(join(init));
            sb.append(" {}\n");
        }
        if (hasChildren) {
            sb.append("    virtual ~").append(name).append("() {}\n");
        }
        if (!inherited.isEmpty() || !own.isEmpty() || hasChildren) sb.append("\n");

        for (String[] f : own) {
            String t = type("C++", f[0]);
            String c = cap(f[1]);
            sb.append("    ").append(t).append(" get").append(c).append("() const { return ")
                    .append(f[1]).append("; }\n");
            sb.append("    void set").append(c).append("(").append(t).append(" ")
                    .append(f[1]).append(") { this->").append(f[1]).append(" = ")
                    .append(f[1]).append("; }\n\n");
        }

        for (String[] m : methods) {
            sb.append("    ").append(type("C++", m[0])).append(" ").append(m[1]).append("(");
            sb.append(paramList("C++", m[2])).append(") {\n");
            sb.append("        // TODO: implement\n");
            if (!m[0].equals("void")) {
                sb.append("        return ").append(defaultValue("C++", m[0])).append(";\n");
            }
            sb.append("    }\n\n");
        }

        sb.append("};\n");
        return sb.toString().replace("\n\n};\n", "\n};\n");
    }

    // ------------------------------------------------------------------
    // C#
    // ------------------------------------------------------------------

    private static String csharp(String name, String parent, List<String[]> inherited,
                                 List<String[]> own, List<String[]> methods) {
        StringBuilder sb = new StringBuilder();
        sb.append("using System;\nusing System.Collections.Generic;\n\n");
        sb.append("public class ").append(name);
        if (parent != null) sb.append(" : ").append(parent);
        sb.append("\n{\n");

        for (String[] f : own) {
            sb.append("    private ").append(type("C#", f[0])).append(" ").append(f[1]).append(";\n");
        }
        if (!own.isEmpty()) sb.append("\n");

        if (!inherited.isEmpty() || !own.isEmpty()) {
            sb.append("    public ").append(name).append("(");
            appendTyped(sb, "C#", inherited, own);
            sb.append(")");
            if (parent != null && !inherited.isEmpty()) {
                sb.append(" : base(").append(names(inherited)).append(")");
            }
            sb.append("\n    {\n");
            for (String[] f : own) {
                sb.append("        this.").append(f[1]).append(" = ").append(f[1]).append(";\n");
            }
            sb.append("    }\n\n");
        }

        for (String[] f : own) {
            sb.append("    public ").append(type("C#", f[0])).append(" ").append(cap(f[1]))
                    .append("\n    {\n")
                    .append("        get { return ").append(f[1]).append("; }\n")
                    .append("        set { ").append(f[1]).append(" = value; }\n    }\n\n");
        }

        for (String[] m : methods) {
            sb.append("    public ").append(type("C#", m[0])).append(" ").append(cap(m[1]))
                    .append("(").append(paramList("C#", m[2])).append(")\n    {\n");
            sb.append("        // TODO: implement\n");
            if (!m[0].equals("void")) {
                sb.append("        return ").append(defaultValue("C#", m[0])).append(";\n");
            }
            sb.append("    }\n\n");
        }

        sb.append("}\n");
        return sb.toString().replace("\n\n}\n", "\n}\n");
    }

    // ------------------------------------------------------------------
    // Python
    // ------------------------------------------------------------------

    private static String python(String name, String parent, List<String[]> inherited,
                                 List<String[]> own, List<String[]> methods) {
        StringBuilder sb = new StringBuilder();
        sb.append("class ").append(name);
        if (parent != null) sb.append("(").append(parent).append(")");
        sb.append(":\n");

        boolean empty = true;

        if (!inherited.isEmpty() || !own.isEmpty()) {
            empty = false;
            sb.append("    def __init__(self");
            for (String[] f : inherited) {
                sb.append(", ").append(snake(f[1])).append(": ").append(type("Python", f[0]));
            }
            for (String[] f : own) {
                sb.append(", ").append(snake(f[1])).append(": ").append(type("Python", f[0]));
            }
            sb.append("):\n");
            if (parent != null) {
                sb.append("        super().__init__(");
                List<String> n = new ArrayList<>();
                for (String[] f : inherited) n.add(snake(f[1]));
                sb.append(join(n)).append(")\n");
            }
            for (String[] f : own) {
                sb.append("        self._").append(snake(f[1])).append(" = ")
                        .append(snake(f[1])).append("\n");
            }
            sb.append("\n");
        }

        for (String[] f : own) {
            empty = false;
            String n = snake(f[1]);
            String t = type("Python", f[0]);
            sb.append("    @property\n    def ").append(n).append("(self) -> ").append(t)
                    .append(":\n        return self._").append(n).append("\n\n");
            sb.append("    @").append(n).append(".setter\n    def ").append(n)
                    .append("(self, value: ").append(t).append("):\n        self._")
                    .append(n).append(" = value\n\n");
        }

        for (String[] m : methods) {
            empty = false;
            sb.append("    def ").append(snake(m[1])).append("(self");
            String params = paramList("Python", m[2]);
            if (!params.isEmpty()) sb.append(", ").append(params);
            sb.append(") -> ").append(m[0].equals("void") ? "None" : type("Python", m[0]))
                    .append(":\n");
            sb.append("        # TODO: implement\n");
            if (m[0].equals("void")) {
                sb.append("        pass\n\n");
            } else {
                sb.append("        return ").append(defaultValue("Python", m[0])).append("\n\n");
            }
        }

        if (empty) sb.append("    pass\n");
        return sb.toString().replaceAll("\n+$", "\n");
    }

    // ------------------------------------------------------------------
    // JavaScript
    // ------------------------------------------------------------------

    private static String javascript(String name, String parent, List<String[]> inherited,
                                     List<String[]> own, List<String[]> methods) {
        StringBuilder sb = new StringBuilder();
        sb.append("class ").append(name);
        if (parent != null) sb.append(" extends ").append(parent);
        sb.append(" {\n");

        for (String[] f : own) sb.append("    #").append(f[1]).append(";\n");
        if (!own.isEmpty()) sb.append("\n");

        if (!inherited.isEmpty() || !own.isEmpty()) {
            List<String> all = new ArrayList<>();
            for (String[] f : inherited) all.add(f[1]);
            for (String[] f : own) all.add(f[1]);
            sb.append("    constructor(").append(join(all)).append(") {\n");
            if (parent != null) {
                sb.append("        super(").append(names(inherited)).append(");\n");
            }
            for (String[] f : own) {
                sb.append("        this.#").append(f[1]).append(" = ").append(f[1]).append(";\n");
            }
            sb.append("    }\n\n");
        }

        for (String[] f : own) {
            sb.append("    get ").append(f[1]).append("() {\n        return this.#")
                    .append(f[1]).append(";\n    }\n\n");
            sb.append("    set ").append(f[1]).append("(value) {\n        this.#")
                    .append(f[1]).append(" = value;\n    }\n\n");
        }

        for (String[] m : methods) {
            sb.append("    ").append(m[1]).append("(").append(paramList("JavaScript", m[2]))
                    .append(") {\n");
            sb.append("        // TODO: implement\n");
            if (!m[0].equals("void")) {
                sb.append("        return ").append(defaultValue("JavaScript", m[0])).append(";\n");
            }
            sb.append("    }\n\n");
        }

        sb.append("}\n");
        return sb.toString().replace("\n\n}\n", "\n}\n");
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private static void appendTyped(StringBuilder sb, String lang, List<String[]> a, List<String[]> b) {
        List<String> parts = new ArrayList<>();
        for (String[] f : a) parts.add(type(lang, f[0]) + " " + f[1]);
        for (String[] f : b) parts.add(type(lang, f[0]) + " " + f[1]);
        sb.append(join(parts));
    }

    private static String names(List<String[]> fields) {
        List<String> n = new ArrayList<>();
        for (String[] f : fields) n.add(f[1]);
        return join(n);
    }

    // "int a, String b" -> the parameters written for the language
    private static String paramList(String lang, String params) {
        List<String> out = new ArrayList<>();
        for (String part : splitTop(params)) {
            String[] t = compact(part).trim().split("\\s+");
            String pType = t.length >= 2 ? t[0] : "String";
            String pName = t[t.length - 1];
            switch (lang) {
                case "Python":
                    out.add(snake(pName) + ": " + type("Python", pType));
                    break;
                case "JavaScript":
                    out.add(pName);
                    break;
                default:
                    out.add(type(lang, pType) + " " + pName);
            }
        }
        return join(out);
    }

    private static String type(String lang, String t) {
        String base = t;
        String inner = null;
        int lt = t.indexOf('<');
        if (lt > 0 && t.endsWith(">")) {
            base = t.substring(0, lt);
            inner = t.substring(lt + 1, t.length() - 1);
        }

        switch (lang) {
            case "C++": {
                String b = base.equals("String") ? "std::string"
                        : base.equals("boolean") ? "bool"
                        : base.equals("List") || base.equals("ArrayList") ? "std::vector"
                        : base;
                if (inner != null) return b + "<" + type("C++", inner.trim()) + ">";
                return b;
            }
            case "C#": {
                String b = base.equals("String") ? "string"
                        : base.equals("boolean") ? "bool"
                        : base.equals("ArrayList") ? "List"
                        : base;
                if (inner != null) return b + "<" + type("C#", inner.trim()) + ">";
                return b;
            }
            case "Python": {
                switch (base) {
                    case "int":
                    case "long":
                    case "short":
                    case "byte":
                        return "int";
                    case "double":
                    case "float":
                        return "float";
                    case "boolean":
                        return "bool";
                    case "String":
                    case "char":
                        return "str";
                    case "List":
                    case "ArrayList":
                        return "list";
                    case "Map":
                    case "HashMap":
                        return "dict";
                    default:
                        return base;
                }
            }
            default:
                return t;
        }
    }

    private static String defaultValue(String lang, String javaType) {
        boolean number = javaType.equals("int") || javaType.equals("long")
                || javaType.equals("short") || javaType.equals("byte");
        boolean decimal = javaType.equals("double") || javaType.equals("float");
        boolean bool = javaType.equals("boolean");
        boolean text = javaType.equals("String");

        if (number) return "0";
        if (decimal) return "0.0";
        switch (lang) {
            case "Python":
                return bool ? "False" : text ? "\"\"" : "None";
            case "C++":
                return bool ? "false" : text ? "\"\"" : "{}";
            case "C#":
                return bool ? "false" : text ? "\"\"" : "null";
            default:
                return bool ? "false" : text ? "\"\"" : "null";
        }
    }

    private static String snake(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) sb.append('_');
                sb.append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    private static String join(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    // splits on commas that are not inside < > or ( )
    private static List<String> splitTop(String s) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int depth = 0;
        for (char c : s.toCharArray()) {
            if (c == '<' || c == '(') depth++;
            else if ((c == '>' || c == ')') && depth > 0) depth--;
            if (c == ',' && depth == 0) {
                if (!cur.toString().trim().isEmpty()) out.add(cur.toString().trim());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        if (!cur.toString().trim().isEmpty()) out.add(cur.toString().trim());
        return out;
    }

    // "Map<String, Integer> m" -> "Map<String,Integer> m"
    private static String compact(String s) {
        StringBuilder sb = new StringBuilder();
        int depth = 0;
        for (char c : s.toCharArray()) {
            if (c == '<') depth++;
            if (depth > 0 && Character.isWhitespace(c)) continue;
            if (c == '>' && depth > 0) depth--;
            sb.append(c);
        }
        return sb.toString();
    }
}