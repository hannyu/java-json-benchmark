package com.github.fabienrenaud.jjb.provider;

import com.cedarsoftware.io.WriteOptions;
import com.dslplatform.json.DslJson;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import com.owlike.genson.Genson;
import flexjson.JSONDeserializer;
import flexjson.JSONSerializer;
import io.quarkus.qson.generator.QsonMapper;
import org.apache.johnzon.mapper.Mapper;

import jakarta.json.bind.Jsonb;

import java.io.IOException;
import org.sjf4j.binding.Binder;
import java.io.OutputStream;
import java.io.Reader;
import us.hebi.quickbuf.JsonSink;
import us.hebi.quickbuf.ProtoMessage;

public interface JsonProvider<T> {

    interface ByteArrayBinder<T> {
        T read(byte[] input) throws IOException;
        void write(T value, OutputStream output) throws IOException;
    }

    interface ReaderBinder<T> {
        T read(Reader input) throws IOException;
        String write(T value) throws IOException;
    }

    ByteArrayBinder<T> sjf4jSimple();

    ByteArrayBinder<T> sjf4jJackson2();
    ByteArrayBinder<T> sjf4jJackson2Portable();
    Binder<?, ?> sjf4jJackson2Runtime();

    ByteArrayBinder<T> sjf4jJackson3();
    ByteArrayBinder<T> sjf4jJackson3Portable();
    Binder<?, ?> sjf4jJackson3Runtime();

    ByteArrayBinder<T> sjf4jFastjson2();

    ReaderBinder<T> sjf4jGson();

    Gson gson();

    ObjectMapper jackson();

    com.fasterxml.jackson.databind.ObjectMapper jackson2();

    ObjectMapper jacksonAfterburner();

    ObjectMapper jacksonBlackbird();

    JsonFactory jacksonFactory();

   jakarta.json.stream.JsonGeneratorFactory jakartajsonFactory();

    jakarta.json.JsonReaderFactory jakartajsonReaderFactory();

    Genson genson();

    Jsonb yasson();

    JSONDeserializer<T> flexjsonDeser();

    JSONSerializer flexjsonSer();

    org.apache.fory.json.ForyJson foryJson();

    Mapper johnzon();

    DslJson<Object> dsljson();

    DslJson<Object> dsljson_reflection();

    jodd.json.JsonParser joddDeser();

    jodd.json.JsonSerializer joddSer();

    com.squareup.moshi.JsonAdapter<T> moshi();

    io.avaje.jsonb.JsonType<T> avajeJsonb_jackson();

    io.avaje.jsonb.JsonType<T> avajeJsonb_default();

    QsonMapper qson();

    ProtoMessage<?> quickbufPojo();

    JsonSink quickbufSink();

    com.bigcloud.djomo.Json djomo();

    io.helidon.json.binding.JsonBinding helidon();

    WriteOptions jsonioWriteOptions();

}
