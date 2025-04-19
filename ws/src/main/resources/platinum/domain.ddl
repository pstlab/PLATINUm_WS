DOMAIN RESCUE { 

    TEMPORAL_MODULE tm = [0, 100], 100;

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
    }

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
        At(location),NavigateTo(location, policy)) {

        VALUE At(?l) [1, +INF]
        MEETS {
            NavigateTo(?d, ?p);
            ?d != ?l;
        }

        VALUE NavigateTo(?d, ?p) [2, +INF]
        MEETS {
            At(?l);
            ?l = ?d;
        }
    }

    COMPONENT RescueMission {FLEXIBLE goal(functional)} : RescueMissionType;
    COMPONENT RobotNavigation {FLEXIBLE position(primitive)} : RobotNavigationType;

    SYNCHRONIZE RescueMission.goal {

        VALUE Explore(?a) {

            d0 RobotNavigation.position.NavigateTo(?w1, ?p1);
            d1 RobotNavigation.position.NavigateTo(?w2, ?p2);
            d2 RobotNavigation.position.NavigateTo(?w3, ?p3);
            d3 RobotNavigation.position.NavigateTo(?w4, ?p4);
            d4 RobotNavigation.position.At(?home);

            CONTAINS [0, +INF] [0, +INF] d0;
            CONTAINS [0, +INF] [0, +INF] d1;
            CONTAINS [0, +INF] [0, +INF] d2;
            CONTAINS [0, +INF] [0, +INF] d3;
            d3 MEETS d4;

            ?w1 = waypoint1;
            ?w2 = waypoint2;
            ?w3 = waypoint3;
            ?w4 = home;
            ?home = home;

            ?p1 = exploration;
            ?p2 = exploration;
            ?p3 = exploration;
            ?p4 = optimized;

            ?a = area1;

        }

    }
}