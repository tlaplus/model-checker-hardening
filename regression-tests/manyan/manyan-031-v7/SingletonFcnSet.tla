---- MODULE SingletonFcnSet ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = [Int -> {3}]
====
