package com.github.fabienrenaud.jjb.provider;

import com.cedarsoftware.io.WriteOptions;
import com.cedarsoftware.io.WriteOptionsBuilder;
import com.dslplatform.json.DslJson;
import com.dslplatform.json.runtime.Settings;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.module.afterburner.AfterburnerModule;
import tools.jackson.module.blackbird.BlackbirdModule;
import com.github.fabienrenaud.jjb.JsonUtils;
import com.github.fabienrenaud.jjb.model.Users;
import com.github.fabienrenaud.jjb.model.quickbuf.QuickbufSchema;
import com.google.gson.Gson;
import com.owlike.genson.Genson;
import com.squareup.moshi.Moshi;

import flexjson.JSONDeserializer;
import io.avaje.jsonb.JsonType;
import io.avaje.json.stream.JsonStream;
import io.avaje.jsonb.jackson.JacksonAdapter;
import io.quarkus.qson.generator.QsonMapper;
import org.apache.johnzon.core.JsonProviderImpl;
import org.apache.johnzon.mapper.Mapper;
import org.eclipse.yasson.JsonBindingProvider;
import org.sjf4j.CompiledInstances;
import org.sjf4j.backend.jackson2.binding.Jackson2Binder;
import org.sjf4j.backend.jackson3.binding.Jackson3Binder;
import org.sjf4j.annotation.Backend;
import org.sjf4j.annotation.binding.CompiledBinder;
import org.sjf4j.annotation.binding.Implementation;
import org.sjf4j.annotation.binding.Read;
import org.sjf4j.annotation.binding.Write;

import java.io.IOException;
import java.io.OutputStream;
import java.io.Reader;
import java.util.Collections;

import jakarta.json.bind.Jsonb;
import us.hebi.quickbuf.JsonSink;
import us.hebi.quickbuf.ProtoMessage;

public class UsersJsonProvider implements JsonProvider<Users> {

    private final UsersSimpleBinder simpleBinder = CompiledInstances.create(UsersSimpleBinder.class);
    private final UsersJackson2Binder jackson2Binder = CompiledInstances.create(UsersJackson2Binder.class);
    private final UsersJackson2PortableBinder jackson2PortableBinder = CompiledInstances.create(UsersJackson2PortableBinder.class);
    private final Jackson2Binder jackson2RuntimeBinder = new Jackson2Binder();
    private final UsersJackson3Binder jackson3Binder = CompiledInstances.create(UsersJackson3Binder.class);
    private final UsersJackson3PortableBinder jackson3PortableBinder = CompiledInstances.create(UsersJackson3PortableBinder.class);
    private final Jackson3Binder jackson3RuntimeBinder = new Jackson3Binder();
    private final UsersFastjson2Binder fastjson2Binder = CompiledInstances.create(UsersFastjson2Binder.class);
    private final UsersGsonBinder gsonBinder = CompiledInstances.create(UsersGsonBinder.class);

    private final Gson gson = new Gson();
    private final jakarta.json.stream.JsonGeneratorFactory jakartaJsonFactory =
            JsonUtils.JAKARTA_JSON_PROVIDER.createGeneratorFactory(null);
    private final jakarta.json.JsonReaderFactory jakartaJsonReaderFactory =
            JsonUtils.JAKARTA_JSON_PROVIDER.createReaderFactory(null);
    // Jackson 3 sorts properties alphabetically by default. The payloads are generated with jackson(), so keep
    // Jackson 2's order; otherwise every SEED would generate differently ordered payloads.
    private final com.fasterxml.jackson.databind.ObjectMapper jackson2 = new com.fasterxml.jackson.databind.ObjectMapper()
            .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
            .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private final ObjectMapper jackson = createJacksonMapper();

    private static ObjectMapper createJacksonMapper() {
        JsonMapper.Builder builder = JsonMapper.builder()
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY);
        if (Boolean.getBoolean("jjb.jackson.noAutoCloseTarget")) {
            builder.disable(tools.jackson.core.StreamWriteFeature.AUTO_CLOSE_TARGET);
        }
        if (Boolean.getBoolean("jjb.jackson.noFlushAfterWriteValue")) {
            builder.disable(tools.jackson.databind.SerializationFeature.FLUSH_AFTER_WRITE_VALUE);
        }
        return builder.build();
    }
    private final ObjectMapper jacksonAfterburner = JsonMapper.builder()
            .addModule(new AfterburnerModule())
            .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
            .build();
    private final ObjectMapper jacksonBlackbird = JsonMapper.builder()
            .addModule(new BlackbirdModule())
            .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
            .build();
    private final JsonFactory jacksonFactory = new JsonFactory();
    private final Genson genson = new Genson();
    private final Jsonb yasson = new JsonBindingProvider().create()
            .withProvider(JsonUtils.JAKARTA_JSON_PROVIDER)
            .build();
    private final JSONDeserializer<Users> flexjsonDeser = new JSONDeserializer<>();
    private final org.apache.fory.json.ForyJson foryJson = org.apache.fory.json.ForyJson.builder().build();
    private final org.apache.johnzon.mapper.Mapper johnzon;
    private final com.squareup.moshi.JsonAdapter<Users> moshi = new Moshi.Builder().build().adapter(Users.class);
    private final QsonMapper qson = new QsonMapper();

    /*
     * DSL-json
     */
    private final DslJson<Object> dsljson = new DslJson<>(Settings.withRuntime().includeServiceLoader());
    private final DslJson<Object> dsljson_reflection = new DslJson<>(Settings.withRuntime());//don't include generated classes

    private final JsonType<Users> avajeJsonb_jackson = io.avaje.jsonb.Jsonb.builder().adapter(new JacksonAdapter(/* serializeNulls */ true, /* serializeEmpty */ true, /* failOnUnknown */ false)).build().type(Users.class);
    private final JsonType<Users> avajeJsonb_default = io.avaje.jsonb.Jsonb.builder().adapter(JsonStream.builder().serializeNulls(true).serializeEmpty(true).failOnUnknown(false).build()).build().type(Users.class);

    private final com.bigcloud.djomo.Json djomo = new com.bigcloud.djomo.Json();
    private final io.helidon.json.binding.JsonBinding helidon = io.helidon.json.binding.JsonBinding.create();

    // json-io WriteOptions is immutable+thread-safe once built; cache one instance per provider
    // to match how every other library here caches its mapper/parser/serializer. Read-side uses
    // JsonIo.toMaps()/toJava() which manage their own option caches internally.
    private final WriteOptions jsonioWriteOptions = new WriteOptionsBuilder().standardJson().build();

    public UsersJsonProvider() {

        // set johnzon JsonReader (default is `JsonProvider.provider()`)
        jakarta.json.spi.JsonProvider johnzonProvider = new JsonProviderImpl();
        johnzon = new org.apache.johnzon.mapper.MapperBuilder()
            .setReaderFactory(johnzonProvider.createReaderFactory(Collections.emptyMap()))
            .setGeneratorFactory(johnzonProvider.createGeneratorFactory(Collections.emptyMap()))
            .build();
    }

    @Override
    public ByteArrayBinder<Users> sjf4jSimple() {
        return simpleBinder;
    }

    @Override
    public ByteArrayBinder<Users> sjf4jJackson2() {
        return jackson2Binder;
    }

    public ByteArrayBinder<Users> sjf4jJackson2Portable() { return jackson2PortableBinder; }
    public Jackson2Binder sjf4jJackson2Runtime() { return jackson2RuntimeBinder; }

    @Override
    public ByteArrayBinder<Users> sjf4jJackson3() {
        return jackson3Binder;
    }

    public ByteArrayBinder<Users> sjf4jJackson3Portable() { return jackson3PortableBinder; }
    public Jackson3Binder sjf4jJackson3Runtime() { return jackson3RuntimeBinder; }

    @Override
    public ByteArrayBinder<Users> sjf4jFastjson2() {
        return fastjson2Binder;
    }

    @Override
    public ReaderBinder<Users> sjf4jGson() {
        return gsonBinder;
    }

    @Override
    public Gson gson() {
        return gson;
    }

    @Override
    public ObjectMapper jackson() {
        return jackson;
    }

    @Override
    public com.fasterxml.jackson.databind.ObjectMapper jackson2() {
        return jackson2;
    }

    @Override
    public ObjectMapper jacksonAfterburner() {
        return jacksonAfterburner;
    }

    @Override
    public ObjectMapper jacksonBlackbird() {
        return jacksonBlackbird;
    }

    @Override
    public JsonFactory jacksonFactory() {
        return jacksonFactory;
    }

    @Override
    public jakarta.json.stream.JsonGeneratorFactory jakartajsonFactory() {
        return jakartaJsonFactory;
    }

    @Override
    public jakarta.json.JsonReaderFactory jakartajsonReaderFactory() {
        return jakartaJsonReaderFactory;
    }

    @Override
    public Genson genson() {
        return genson;
    }

    @Override
    public Jsonb yasson() {
        return yasson;
    }

    @Override
    public JSONDeserializer<Users> flexjsonDeser() {
        return flexjsonDeser;
    }

    @Override
    public flexjson.JSONSerializer flexjsonSer() {
        return FLEXJSON_SER.get();
    }

    @Override
    public org.apache.fory.json.ForyJson foryJson() {
        return foryJson;
    }

    @Override
    public Mapper johnzon() {
        return johnzon;
    }

    @Override
    public DslJson<Object> dsljson() {
        return dsljson;
    }

    @Override
    public DslJson<Object> dsljson_reflection() {
        return dsljson_reflection;
    }

    @Override
    public jodd.json.JsonParser joddDeser() {
        return JODD_DESER.get();
    }

    @Override
    public jodd.json.JsonSerializer joddSer() {
        return JODD_SER.get();
    }

    @Override
    public com.squareup.moshi.JsonAdapter<Users> moshi() {
        return moshi;
    }

    @Override
    public JsonType<Users> avajeJsonb_jackson() {
        return avajeJsonb_jackson;
    }

    @Override
    public JsonType<Users> avajeJsonb_default() {
        return avajeJsonb_default;
    }

    private static final ThreadLocal<flexjson.JSONSerializer> FLEXJSON_SER = ThreadLocal.withInitial(flexjson.JSONSerializer::new);

    @Override
    public QsonMapper qson() {
        return qson;
    }

    private static final ThreadLocal<jodd.json.JsonParser> JODD_DESER = ThreadLocal.withInitial(jodd.json.JsonParser::new);

    private static final ThreadLocal<jodd.json.JsonSerializer> JODD_SER = ThreadLocal.withInitial(jodd.json.JsonSerializer::new);

    @Override
    public ProtoMessage<?> quickbufPojo() {
        return QUICKBUF_MESSAGE.get();
    }

    @Override
    public JsonSink quickbufSink() {
        return QUICKBUF_SINK.get();
    }

    @Override
    public com.bigcloud.djomo.Json djomo() {
        return djomo;
    }

    @Override
    public io.helidon.json.binding.JsonBinding helidon() {
        return helidon;
    }

    @Override
    public WriteOptions jsonioWriteOptions() {
        return jsonioWriteOptions;
    }

    private static final ThreadLocal<QuickbufSchema.Users> QUICKBUF_MESSAGE = ThreadLocal.withInitial(QuickbufSchema.Users::newInstance);
    private static final ThreadLocal<JsonSink> QUICKBUF_SINK = ThreadLocal.withInitial(() -> JsonSink.newInstance()
            .setPrettyPrinting(false)
            .setPreserveProtoFieldNames(true)
            .setWriteEnumsAsInts(false));


    @CompiledBinder(backend = Backend.SIMPLE)
    public interface UsersSimpleBinder extends JsonProvider.ByteArrayBinder<Users> {
        @Read
        Users read(byte[] bytes) throws IOException;
        @Write
        void write(Users value, OutputStream output) throws IOException;
    }

    @CompiledBinder(backend = Backend.JACKSON2)
    public interface UsersJackson2Binder extends JsonProvider.ByteArrayBinder<Users> {
        @Read
        Users read(byte[] bytes) throws IOException;
        @Write
        void write(Users value, OutputStream output) throws IOException;
    }

    @CompiledBinder(backend = Backend.JACKSON2, implementation = Implementation.PORTABLE)
    public interface UsersJackson2PortableBinder extends JsonProvider.ByteArrayBinder<Users> {
        @Read Users read(byte[] input) throws IOException;
        @Write void write(Users value, OutputStream output) throws IOException;
    }

    @CompiledBinder(backend = Backend.JACKSON3)
    public interface UsersJackson3Binder extends JsonProvider.ByteArrayBinder<Users> {
        @Read
        Users read(byte[] bytes) throws IOException;
        @Write
        void write(Users value, OutputStream output) throws IOException;
    }

    @CompiledBinder(backend = Backend.JACKSON3, implementation = Implementation.PORTABLE)
    public interface UsersJackson3PortableBinder extends JsonProvider.ByteArrayBinder<Users> {
        @Read Users read(byte[] input) throws IOException;
        @Write void write(Users value, OutputStream output) throws IOException;
    }

    @CompiledBinder(backend = Backend.FASTJSON2)    public interface UsersFastjson2Binder extends JsonProvider.ByteArrayBinder<Users> {
        @Read
        Users read(byte[] bytes) throws IOException;
        @Write
        void write(Users value, OutputStream output) throws IOException;
    }

    @CompiledBinder(backend = Backend.GSON)
    public interface UsersGsonBinder extends JsonProvider.ReaderBinder<Users> {
        @Read
        Users read(Reader input) throws IOException;
        @Write
        String write(Users value) throws IOException;
    }

}
