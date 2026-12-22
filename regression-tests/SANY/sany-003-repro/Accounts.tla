---- MODULE Accounts ----
EXTENDS Integers

CONSTANT Accounts
VARIABLE balance, correction

Init == balance = [a \in Accounts |-> 0] /\ correction = 0

Next ==
  /\ \E a \in Accounts : balance' = [balance EXCEPT ![a] = @ + 1]
  /\ correction' = -(IF \A a, b \in Accounts : balance'[a] = balance'[b] THEN 0 ELSE 1)

Spec == Init /\ [][Next]_<<balance, correction>>

\* Not in the finding: without a bound the model has infinitely many states.
Bound == \A a \in Accounts : balance[a] < 3
====
