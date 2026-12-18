---- MODULE FilterDomainError ----

VARIABLE value

Init == value = UNION ({s \in SUBSET ({}):
  ([[i \in {} |-> FALSE] EXCEPT !["missing"] = FALSE])["missing"]
})
Next == UNCHANGED value
Inv == TRUE

====
