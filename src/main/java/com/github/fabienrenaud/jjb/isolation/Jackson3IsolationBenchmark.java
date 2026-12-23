package com.github.fabienrenaud.jjb.isolation;

import com.github.fabienrenaud.jjb.data.gen.UsersGenerator;
import com.github.fabienrenaud.jjb.model.Users;
import org.openjdk.jmh.annotations.*;
import org.sjf4j.CompiledInstances;
import org.sjf4j.annotation.Backend;
import org.sjf4j.annotation.binding.*;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.security.MessageDigest;
import java.util.HexFormat;

@State(Scope.Thread)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
public class Jackson3IsolationBenchmark {
    @Param({"10", "100"}) public int size;
    @Param({"external", "internal"}) public String dataset;
    private Users users;
    private Users[] rotatingUsers;
    private int rotatingIndex;
    private JsonMapper mapper;
    private UsersBinder binder;
    private ByteArrayOutputStream out;

    @CompiledBinder(backend = Backend.JACKSON3)
    public interface UsersBinder {
        @Write void write(Users value, OutputStream output) throws IOException;
    }

    @Setup(Level.Trial)
    public void setup() throws Exception {
        if ("internal".equals(dataset)) {
            users = InternalUsersGenerator.users(size * 1000, Long.parseLong(System.getenv("SEED")));
        } else {
            users = new Users();
            new UsersGenerator().populate(users, size * 1000);
        }
        rotatingUsers = new Users[32];
        for (int i = 0; i < rotatingUsers.length; i++) {
            if ("internal".equals(dataset)) {
                rotatingUsers[i] = InternalUsersGenerator.users(size * 1000, Long.parseLong(System.getenv("SEED")) + i + 1);
            } else {
                rotatingUsers[i] = new Users();
                new UsersGenerator().populate(rotatingUsers[i], size * 1000);
            }
        }
        rotatingIndex = 0;
        mapper = JsonMapper.builder().disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY).build();
        binder = CompiledInstances.create(UsersBinder.class);
        out = new ByteArrayOutputStream();
        byte[] nativeBytes = mapper.writeValueAsBytes(users);
        binder.write(users, out);
        byte[] compiledBytes = out.toByteArray();
        if (!users.equals(mapper.readValue(nativeBytes, Users.class)) ||
                !users.equals(mapper.readValue(compiledBytes, Users.class))) {
            throw new IllegalStateException("Serialization roundtrip mismatch");
        }
        System.out.printf("fixture dataset=%s size=%d users=%d nativeBytes=%d compiledBytes=%d identical=%s sha256=%s jackson=%s binder=%s%n",
                dataset, size, users.getUsers().size(), nativeBytes.length, compiledBytes.length,
                Arrays.equals(nativeBytes, compiledBytes),
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(nativeBytes)),
                mapper.version(), binder.getClass().getName());
        out.reset();
    }

    @Benchmark public Object nativeFixed() throws Exception {
        out.reset();
        mapper.writeValue(out, users);
        return out;
    }

    @Benchmark public Object compiledFixed() throws Exception {
        out.reset();
        binder.write(users, out);
        return out;
    }

    @Benchmark public Object nativeRotating() throws Exception {
        out.reset();
        mapper.writeValue(out, rotatingUsers[rotatingIndex++ & (rotatingUsers.length - 1)]);
        return out;
    }

    @Benchmark public Object compiledRotating() throws Exception {
        out.reset();
        binder.write(rotatingUsers[rotatingIndex++ & 31], out);
        return out;
    }
}
