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
import java.io.IOException;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
public class Jackson3IsolationBenchmark {

    @State(Scope.Thread)
    public static class FixedState {
        @Param({"100"}) public int size;
        Users users;
        JsonMapper mapper;
        UsersBinder binder;
        ByteArrayOutputStream out;

        @Setup(Level.Trial)
        public void setup() throws Exception {
            users = new Users();
            new UsersGenerator().populate(users, size * 1000);
            mapper = JsonMapper.builder().disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY).build();
            binder = CompiledInstances.create(UsersBinder.class);
            out = new ByteArrayOutputStream();
            verify(users, mapper, binder, out);
            System.out.printf("fixture=fixed size=%d bytes=%d%n", size, mapper.writeValueAsBytes(users).length);
        }
    }

    @State(Scope.Thread)
    public static class RotatingState {
        @Param({"100"}) public int size;
        @Param({"1", "128", "512"}) public int workingSet;
        Users[] users;
        int index;
        JsonMapper mapper;
        UsersBinder binder;
        ByteArrayOutputStream out;

        @Setup(Level.Trial)
        public void setup() throws Exception {
            users = new Users[workingSet];
            long total = 0;
            int min = Integer.MAX_VALUE;
            int max = 0;
            for (int i = 0; i < users.length; i++) {
                users[i] = new Users();
                new UsersGenerator().populate(users[i], size * 1000);
            }
            mapper = JsonMapper.builder().disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY).build();
            binder = CompiledInstances.create(UsersBinder.class);
            out = new ByteArrayOutputStream();
            for (Users user : users) {
                byte[] nativeBytes = mapper.writeValueAsBytes(user);
                binder.write(user, out);
                byte[] compiledBytes = out.toByteArray();
                if (!Arrays.equals(nativeBytes, compiledBytes)) {
                    throw new IllegalStateException("Native/Compiled output mismatch");
                }
                min = Math.min(min, nativeBytes.length);
                max = Math.max(max, nativeBytes.length);
                total += nativeBytes.length;
                out.reset();
            }
            System.out.printf("fixture=rotating size=%d workingSet=%d bytes[min/avg/max]=%d/%.1f/%d%n",
                    size, workingSet, min, (double) total / users.length, max);
        }
    }

    @CompiledBinder(backend = Backend.JACKSON3)
    public interface UsersBinder {
        @Write void write(Users value, OutputStream output) throws IOException;
    }

    private static void verify(Users user, JsonMapper mapper, UsersBinder binder,
                               ByteArrayOutputStream out) throws Exception {
        byte[] nativeBytes = mapper.writeValueAsBytes(user);
        binder.write(user, out);
        if (!Arrays.equals(nativeBytes, out.toByteArray())) {
            throw new IllegalStateException("Native/Compiled output mismatch");
        }
        out.reset();
    }

    @Benchmark public Object nativeFixed(FixedState state) throws Exception {
        state.out.reset();
        state.mapper.writeValue(state.out, state.users);
        return state.out;
    }

    @Benchmark public Object compiledFixed(FixedState state) throws Exception {
        state.out.reset();
        state.binder.write(state.users, state.out);
        return state.out;
    }

    @Benchmark public Object nativeRotating(RotatingState state) throws Exception {
        state.out.reset();
        state.mapper.writeValue(state.out, state.users[state.index++ & (state.users.length - 1)]);
        return state.out;
    }

    @Benchmark public Object compiledRotating(RotatingState state) throws Exception {
        state.out.reset();
        state.binder.write(state.users[state.index++ & (state.users.length - 1)], state.out);
        return state.out;
    }
}
