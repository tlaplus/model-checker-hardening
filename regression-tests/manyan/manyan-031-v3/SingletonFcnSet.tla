---- MODULE SingletonFcnSet ----
EXTENDS Integers
VARIABLE x
Init == x = {[Int -> {3}]}
Next == UNCHANGED x
====
