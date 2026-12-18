---- MODULE NestedFold ----
EXTENDS Integers, Apalache
VARIABLE x
Inner(a, b) == <<>>[1]
Middle(a, b) == ApaFoldSet(Inner, a, {1})
Outer(a, b) == ApaFoldSet(Middle, a, {1, 2, 3})
Init == x = ApaFoldSet(Outer, 0, {1, 2, 3})
Next == UNCHANGED x
====
