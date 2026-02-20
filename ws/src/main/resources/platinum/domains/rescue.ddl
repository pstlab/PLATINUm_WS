DOMAIN ACTING { 

    TEMPORAL_MODULE tm = [0, 10000], 100;

    PAR_TYPE EnumerationParameterType area = {
        area1, area2, area3
    };

    PAR_TYPE EnumerationParameterType location = {
        home, waypoint1, waypoint2, waypoint3, waypoint4
    };

    PAR_TYPE EnumerationParameterType human = {
        victim1, victim2
    };

    PAR_TYPE EnumerationParameterType policy = {
        exploration, optimized, followme, safety
    };

    COMP_TYPE SingletonStateVariable RescueMissionType(
        Idle(), Explore(area), Rescue(human)) {

        VALUE Idle() [1, +INF]
        MEETS {
            Explore(?a);
            Rescue(?h);
        }

        VALUE Explore(?a) [5, +INF]
        MEETS {
            Idle();
        }

        VALUE Rescue(?h) [10, +INF]
        MEETS {
            Idle();
        }
    }

    COMP_TYPE SingletonStateVariable RobotNavigationType(
        At(location),_NavigateTo(location, policy)) {

        VALUE At(?l) [1, +INF]
        MEETS {
            _NavigateTo(?d, ?p);
            ?d != ?l;
        }

        VALUE _NavigateTo(?d, ?p) [1, 200]
        MEETS {
            At(?l);
            ?l = ?d;
        }
    }

    COMPONENT RescueMission {FLEXIBLE goal(functional)} : RescueMissionType;
    COMPONENT RobotNavigation {FLEXIBLE position(primitive)} : RobotNavigationType;

    SYNCHRONIZE RescueMission.goal {

        VALUE Explore(?a) {

            d0 RobotNavigation.position._NavigateTo(?w1, ?p1);
            d1 RobotNavigation.position._NavigateTo(?w2, ?p2);
            d2 RobotNavigation.position._NavigateTo(?w3, ?p3);


            CONTAINS [0, +INF] [0, +INF] d0;
            CONTAINS [0, +INF] [0, +INF] d1;
            CONTAINS [0, +INF] [0, +INF] d2;

            ?w1 = waypoint1;
            ?w2 = waypoint2;
            ?w3 = waypoint3;

            ?p1 = exploration;
            ?p2 = exploration;
            ?p3 = exploration;

            ?a = area1;
        }

    }
}
