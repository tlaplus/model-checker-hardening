---- MODULE SingletonFcnSet ----
EXTENDS Integers
VARIABLE x
Init == x = [{1} -> Int]
Next == UNCHANGED x
====
