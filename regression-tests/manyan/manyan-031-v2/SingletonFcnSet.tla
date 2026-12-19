---- MODULE SingletonFcnSet ----
EXTENDS Integers
VARIABLE x
Init == x = [Nat -> {3}]
Next == UNCHANGED x
====
