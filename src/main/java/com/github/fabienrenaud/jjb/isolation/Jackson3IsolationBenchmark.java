package com.github.fabienrenaud.jjb.isolation;

import com.github.fabienrenaud.jjb.data.gen.UsersGenerator;
import com.github.fabienrenaud.jjb.model.Users;
import org.openjdk.jmh.annotations.*;
import org.sjf4j.CompiledInstances;
import org.sjf4j.annotation.Backend;
import org.sjf4j.annotation.binding.CompiledBinder;
import org.sjf4j.annotation.binding.Write;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

@State(Scope.Thread)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
public class Jackson3IsolationBenchmark {

    @Param({"native", "compiled"})
    public String implementation;

    @Param({"1", "128", "512"})
    public int workingSet;

    private Users[] users;
    private int index;
    private JsonMapper mapper;
    private UsersBinder binder;
    private ByteArrayOutputStream out;

    @CompiledBinder(backend = Backend.JACKSON3)
    public interface UsersBinder {
        @Write void write(Users value, OutputStream output) throws IOException;
    }

    @Setup(Level.Trial)
    public void setup() throws Exception {
        users = new Users[workingSet];
        UsersGenerator generator = new UsersGenerator();
        for (int i = 0; i < users.length; i++) {
            users[i] = new Users();
            generator.populate(users[i], 100_000);
        }

        mapper = JsonMapper.builder()
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
        binder = CompiledInstances.create(UsersBinder.class);
        out = new ByteArrayOutputStream();

        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        int minBytes = Integer.MAX_VALUE;
        int maxBytes = 0;
        long totalBytes = 0;
        for (Users user : users) {
            byte[] nativeBytes = mapper.writeValueAsBytes(user);
            binder.write(user, out);
            byte[] compiledBytes = out.toByteArray();
            if (!Arrays.equals(nativeBytes, compiledBytes)) {
                throw new IllegalStateException("Native/Compiled output mismatch");
            }
            minBytes = Math.min(minBytes, nativeBytes.length);
            maxBytes = Math.max(maxBytes, nativeBytes.length);
            totalBytes += nativeBytes.length;
            digest.update(nativeBytes);
            out.reset();
        }
        System.out.printf("fixture implementation=%s workingSet=%d bytes[min/avg/max]=%d/%.1f/%d sha256=%s%n",
                implementation, workingSet, minBytes, (double) totalBytes / users.length,
                maxBytes, toHex(digest.digest()));
        index = 0;
    }

    @Benchmark
    public Object write() throws IOException {
        out.reset();
        Users user = users[index++ & (users.length - 1)];
        if ("native".equals(implementation)) {
            mapper.writeValue(out, user);
        } else {
            binder.write(user, out);
        }
        return out;
    }

    private static String toHex(byte[] bytes) {
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) result.append(String.format("%02x", value));
        return result.toString();
    }
}
