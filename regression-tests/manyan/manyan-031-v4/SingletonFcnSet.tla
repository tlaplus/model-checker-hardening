---- MODULE SingletonFcnSet ----
EXTENDS Integers
VARIABLE x
Init == x = [Int -> {3, 4}]
Next == UNCHANGED x
====
