------------------------------- MODULE FuzzInput -------------------------------

EXTENDS Integers

VARIABLE exprValue

Init == exprValue = ((<>TRUE) % 1)

Next == UNCHANGED exprValue

===============================================================================
