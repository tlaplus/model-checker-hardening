---- MODULE FuzzInput ----
EXTENDS Integers, Sequences, FiniteSets, TLC, Apalache, Variants

VARIABLE
  \* @type: Int;
  var0

VARIABLE
  \* @type: Int;
  step

Init == var0 = 0 /\ step = 0
Next == var0' = Head(<<>>) /\ step' = step + 1
Inv == var0 >= 0
Bound == step <= 5
====
