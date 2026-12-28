package dev.elistrr.optimizer;

import java.util.List;

public interface ItemView {
    String name();

    int id();

    int damage();

    int maxDamage();

    int count();

    int[][] enchantments();

    List<String> nbt(String[] path);
}