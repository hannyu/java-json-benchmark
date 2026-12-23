package com.github.fabienrenaud.jjb.support;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public enum Library {
    GSON,
    HELIDON,
    JACKSON,
    JACKSON2,
    JACKSON_FRESH,
    JACKSON2_FRESH,
    JACKSON_COPY,
    JACKSON_FRESH_COPY,
    SJF4J_JACKSON3_COPY,
    SJF4J_JACKSON3_FRESH_COPY,
    SJF4J_JACKSON2_FRESH,
    SJF4J_JACKSON3_FRESH,
    JACKSON_AFTERBURNER,
    JACKSON_BLACKBIRD,
    ORGJSON,
    YASSON,
    GENSON,
    JAKARTAJSON,
    FLEXJSON,
    FASTJSON,
    FORYJSON,
    JSONIO,
    JOHNZON,
    JSONSMART,
    DSLJSON,
    DSLJSON_REFLECTION,
    AVAJEJSONB_JACKSON,
    AVAJEJSONB,
    LOGANSQUARE,
    JSONSIMPLE,
    NANOJSON,
    JODD,
    MOSHI,
    TAPESTRY,
    MINIMALJSON,
    MJSON,
    QSON,
    UNDERSCORE_JAVA,
    PUREJSON,
    ANTONS,
    QUICKBUF_JSON,
    WAST,
    DJOMO,
    SJF4J_SIMPLE,
    SJF4J_FASTJSON2,
    SJF4J_JACKSON2,
    SJF4J_JACKSON2_PORTABLE,
    SJF4J_JACKSON2_RUNTIME,
    SJF4J_JACKSON3,
    SJF4J_JACKSON3_PORTABLE,
    SJF4J_JACKSON3_RUNTIME,
    SJF4J_GSON;

    public static Set<Library> fromCsv(String str) {
        if (str == null || str.trim().isEmpty()) {
            return Collections.emptySet();
        }

        Set<Library> libs = new HashSet<>();
        String[] vals = str.trim().toUpperCase().split(",");
        for (String v : vals) {
            libs.add(Library.valueOf(v));
        }

        return libs;
    }

    @Override
    public String toString() {
        return name().toLowerCase();
    }
}
