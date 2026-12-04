# Auto-logging observes every Journey in a Route's window

The background worker records a Trip Observation for every Journey that departs within a Route's departure window, not only the train the user actually took. The app cannot know which train the user boarded, and the risk engine needs at least 5 observations per hour slot before it can say anything; observing every Journey fills the history several times faster. As a consequence, the Log contains trains the user did not ride, and "Trip Observation" deliberately means "how a Journey ran", not "a trip the user made".
