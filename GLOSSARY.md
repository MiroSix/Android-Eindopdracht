# OpTijd

OpTijd helps train travellers in Belgium save their regular routes, follow live departures, and build a personal history of how their trains actually ran, from which it predicts the risk of missing a transfer.

## Language

### Travel

**Route**:
A user's saved, recurring travel pair: a departure station, a destination station and optionally one transfer station.
_Avoid_: Traject (in code), itinerary, saved trip

**Departure Window**:
The time range on a Route's travel days (e.g. 07:00–09:00) within which the user usually departs; Journeys departing inside it are observed automatically.
_Avoid_: Time slot, travel time

**Direct Route**:
A Route without a transfer station.
_Avoid_: Simple route, non-transfer route

**Station**:
A Belgian railway station as known by iRail, identified by its iRail station id.
_Avoid_: Stop, halt

**Journey**:
One concrete travel option for a Route at a specific time, consisting of one train or two trains with a Transfer between them.
_Avoid_: Connection, itinerary, ride

**Departure**:
A specific train leaving a specific Station at a scheduled time.
_Avoid_: Train (when the time-bound departure is meant), connection

**Train**:
A train service identified by its vehicle id (e.g. IC 1832), independent of date.
_Avoid_: Vehicle (outside the API layer)

**Transfer**:
Changing from the first train to the second train at the transfer station of a Route.
_Avoid_: Connection, change, aansluiting (in code)

**Missed Transfer**:
A Transfer that fails because the first train arrives too late (or a train is cancelled) for the traveller to catch the second train.
_Avoid_: Missed connection

### History

**Trip Observation**:
A recorded snapshot of how one Journey on a Route actually ran: delays, platform, cancellation and the weather at departure time.
_Avoid_: Ride, rit, trip, log entry

**Log**:
The user's collection of Trip Observations.
_Avoid_: Logbook, history (as a noun for the screen)

### Risk and reliability

**Transfer Risk**:
The predicted probability that a given Departure on a Route leads to a Missed Transfer.
_Avoid_: Risk score, chance

**Reliability**:
Summary statistics of how punctual a Route has been: share on time, average delay and 90th-percentile delay.
_Avoid_: Punctuality score

**Safest Departure**:
The upcoming Departure on a Route with the lowest Transfer Risk.
_Avoid_: Recommended train, best train
