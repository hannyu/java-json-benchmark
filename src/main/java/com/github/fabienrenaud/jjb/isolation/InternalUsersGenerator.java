package com.github.fabienrenaud.jjb.isolation;

import com.github.fabienrenaud.jjb.model.Users;

import java.util.ArrayList;
import java.util.Random;

/**
 * Reproduces the workload shape of java-json-benchmark's UsersGenerator and
 * ClientsGenerator (default: one approximately 1 KB payload).
 *
 * <p>Keep a separate RNG per model: java-json-benchmark runs each data type
 * independently, with RandomUtils seeded from the SEED environment variable.
 * For comparable strings, the local generator reproduces Commons Lang 3.12.0's
 * seeded ASCII sampling and retry behavior used by the upstream generator.
 *
 * <p>The upstream generators estimate JSON sizes while populating objects,
 * rather than guaranteeing exact byte lengths. We retain their estimates and
 * early-exit rules so array/list length distributions stay comparable.
 */
public final class InternalUsersGenerator {

    private InternalUsersGenerator() {
    }

    public static Users users(int targetBytes, long seed) {
        Random random = new Random(seed);
        Users root = new Users();
        root.setUsers(new ArrayList<>());
        int approxSize = 12; // {"users":[]}

        while (approxSize < targetBytes) {
            approxSize += appendUser(root, targetBytes - approxSize, random);
            approxSize++; // comma
        }
        return root;
    }

    private static int appendUser(Users root, int available, Random random) {
        int size = 2; // {}
        Users.User user = new Users.User();

        user.setId(numeric(random, 20));
        size += 9 + user.getId().length();
        user.setIndex(random.nextInt(Integer.MAX_VALUE));
        size += 11 + Integer.toString(user.getIndex()).length();
        user.setGuid(alphanumeric(random, 20));
        size += 10 + user.getGuid().length();
        user.setIsActive(random.nextInt(2) == 1);
        size += 17 + (user.getIsActive() ? 4 : 5);
        user.setBalance(alphanumeric(random, 20));
        size += 16 + user.getBalance().length();
        user.setPicture(alphanumeric(random, 100));
        size += 16 + user.getPicture().length();
        user.setAge(random.nextInt(100));
        size += 9 + Integer.toString(user.getAge()).length();
        user.setEyeColor(alphanumeric(random, 20));
        size += 17 + user.getEyeColor().length();
        user.setName(alphanumeric(random, 20));
        size += 10 + user.getName().length();
        user.setGender(alphanumeric(random, 20));
        size += 12 + user.getGender().length();
        user.setCompany(alphanumeric(random, 20));
        size += 13 + user.getCompany().length();
        user.setEmail(alphanumeric(random, 20));
        size += 11 + user.getEmail().length();
        user.setPhone(alphanumeric(random, 20));
        size += 11 + user.getPhone().length();
        user.setAddress(alphanumeric(random, 20));
        size += 13 + user.getAddress().length();
        user.setAbout(alphanumeric(random, 20));
        size += 11 + user.getAbout().length();
        user.setRegistered(alphanumeric(random, 20));
        size += 16 + user.getRegistered().length();
        user.setLatitude(random.nextDouble() * 90);
        size += 14 + Double.toString(user.getLatitude()).length();
        user.setLongitude(random.nextDouble() * 180);
        size += 15 + Double.toString(user.getLongitude()).length();

        user.setTags(new ArrayList<>());
        size += 10;
        int tagCount = random.nextInt(50);
        for (int i = 0; i < tagCount; i++) {
            if (size > available) break;
            String tag = alphanumeric(random, 10);
            user.getTags().add(tag);
            size += tag.length();
        }

        user.setFriends(new ArrayList<>());
        size += 13;
        int friendCount = random.nextInt(50);
        for (int i = 0; i < friendCount; i++) {
            if (size > available) break;
            String id = Integer.toString(random.nextInt(10000));
            String name = alphabetic(random, 30);
            user.getFriends().add(Users.Friend.create(id, name));
            size += id.length() + name.length() + 20;
        }

        user.setGreeting(alphanumeric(random, 20));
        size += 14 + user.getGreeting().length();
        user.setFavoriteFruit(alphanumeric(random, 20));
        size += 19 + user.getFavoriteFruit().length();

        root.getUsers().add(user);
        return size;
    }

    private static String numeric(Random random, int count) {
        return randomAscii(random, count, false, true);
    }

    private static String alphabetic(Random random, int count) {
        return randomAscii(random, count, true, false);
    }

    private static String alphanumeric(Random random, int count) {
        return randomAscii(random, count, true, true);
    }

    /**
     * Matches Commons Lang 3.12.0's seeded RandomStringUtils selection for
     * letters and digits: sample printable ASCII from ' ' through 'z' and
     * retry rejected characters without consuming a position in the result.
     */
    private static String randomAscii(Random random, int count, boolean letters, boolean numbers) {
        StringBuilder result = new StringBuilder(count);
        while (result.length() < count) {
            int codePoint = random.nextInt('z' - ' ' + 1) + ' ';
            if ((letters && Character.isLetter(codePoint)) || (numbers && Character.isDigit(codePoint))) {
                result.append((char) codePoint);
            }
        }
        return result.toString();
    }
}
