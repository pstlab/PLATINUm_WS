DOMAIN RESCUE { 

    TEMPORAL_MODULE tm = [0, 200], 100;

    // areas mapped to list of locations 
    PAR_TYPE EnumerationParameterType area = {
        area1, area2, area3
    };

    // known locations with coordinates
    PAR_TYPE EnumerationParameterType location = {
        home, recharge, 
        waypoint1, waypoint2, waypoint3,   // area1
        waypoint4, waypoint5, waypoint6    // area2
    };

    // type of objects expected to be found in the environment
    PAR_TYPE EnumerationParameterType object = {
        human, hazard, building, unknown
    };

    COMP_TYPE SingletonStateVariable HumanResourceType(
        At(location),
        Rescue(object, location),
        Search(area),
        Medical(object, location),
        Stabilization(object, location)
    ) {

        VALUE At(?l) [1, +INF]
        MEETS {
            Rescue(?h, ?l);
            Search(?a);
            Medical(?h, ?l);
            Stabilization(?o, ?l);
        }

        VALUE Rescue(?h, ?l) [1, +INF]
        MEETS {
            At(?l0);
            ?l0 = ?l;
        }

        VALUE Search(?a) [1, +INF]
        MEETS {
            At(?l);
        }

        VALUE Medical(?h, ?l) [1, +INF]
        MEETS { 
            At(?l);
        }

        VALUE Stabilization(?o, ?l) [1, +INF]
        MEETS {
            At(?l0);
            ?l0 = ?l;
        }
    }

    COMP_TYPE SingletonStateVariable AerialVehicleType(
        At(location),
        _NavigateTo(location),
        _Inspect(object, location)
    ) {

        VALUE At(?l) [1, +INF]
        MEETS {
            _NavigateTo(?l);
            _Inspect(?o, ?l);
        }

        VALUE _NavigateTo(?l) [10, 100]
        MEETS {
            At(?l0);
            ?l0 = ?l;
        }

        VALUE _Inspect(?o, ?l) [1, 20]
        MEETS {
           At(?l0);
           ?l0 = ?l;
        }
    }

    COMP_TYPE SingletonStateVariable GroundVehicleType(
        At(location),
        _NavigateTo(location),
        _Inspect(object, location),
        _Approach(object, location),
        Recharge(location)
    ) {

        VALUE At(?l) [1, +INF]
        MEETS {
            _NavigateTo(?l);
            _Inspect(?o, ?l);
            _Approach(?o, ?l);
            Recharge(?l);
        }

        VALUE _NavigateTo(?l) [10, 100]
        MEETS {
            At(?l0);
            ?l0 = ?l;
        }

        VALUE _Inspect(?o, ?l) [1, 20]
        MEETS {
            At(?l0);
            ?l0 = ?l;
        }

        VALUE _Approach(?o, ?l) [5, 50]
        MEETS {
            At(?l0);
            ?l0 = ?l;
        }

        VALUE Recharge(?l) [50, 100]
        MEETS {
            At(?l0);
            ?l0 = ?l;
        }
    }


    COMP_TYPE SingletonStateVariable MissionType(
        Idle(), 
        ExploreArea1(),
        ExploreArea2(),
        Search(object, area),
        Rescue(object, location),
        Assessment(object, location)
    ) {

        VALUE Idle() [1, +INF]
        MEETS {
            ExploreArea1();
            ExploreArea2();
            Search(?o, ?l);
            Rescue(?h, ?l);
            Assessment(?o, ?l);
        }

        VALUE ExploreArea1() [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ExploreArea2() [1, +INF]
        MEETS {
            Idle();
        }
            
        VALUE Search(?o, ?l) [1, +INF]
        MEETS {
            Idle();
        }
        
        VALUE Rescue(?h, ?l) [1, +INF]
        MEETS {
            Idle();
        }
        
        VALUE Assessment(?o, ?l) [1, +INF]
        MEETS {
            Idle();
        }
    }

    COMPONENT Mission {FLEXIBLE goal(functional)} : MissionType;
    COMPONENT GT {FLEXIBLE operations(primitive)} : HumanResourceType;
    COMPONENT UGV {FLEXIBLE actions(primitive)} : GroundVehicleType;
    COMPONENT UAV {FLEXIBLE tasks(primitive)} : AerialVehicleType;


    SYNCHRONIZE Mission.goal {

        VALUE Assessment(?o, ?l) {

            d0 UGV.actions._NavigateTo(?l0);
            d1 UGV.actions._Approach(?o1, ?l1);


            START-START [0, 0] d0;
            d0 BEFORE [0, +INF] d1;

            ?l0 = ?l;
            ?l1 = ?l;
            ?o1 = ?o;
        }

        // area1
        VALUE ExploreArea1() {

            d0 UGV.actions._NavigateTo(?l1);
            d1 UGV.actions._NavigateTo(?l2);
            d2 UGV.actions._NavigateTo(?l3);

            START-START [0, 0] d0;
            d0 BEFORE [0, +INF] d1;
            d1 BEFORE [0, +INF] d2;

            // mapping of area to waypoints
            ?l1 = waypoint1;
            ?l2 = waypoint3;
            ?l3 = waypoint2; 
        }

        VALUE ExploreArea1() {

            d0 UAV.tasks._NavigateTo(?l1);
            d1 UAV.tasks._NavigateTo(?l2);
            d2 UAV.tasks._NavigateTo(?l3);

            START-START [0, 0] d0;
            d0 BEFORE [0, +INF] d1;
            d1 BEFORE [0, +INF] d2;

            // mapping of area to waypoints
            ?l1 = waypoint1;
            ?l2 = waypoint3;
            ?l3 = waypoint2; 
        }

        // area2
        VALUE ExploreArea2() {

            d0 UGV.tasks._NavigateTo(?l1);
            d1 UGV.tasks._NavigateTo(?l2);
            d2 UGV.tasks._NavigateTo(?l3);

            START-START [0, 0] d0;
            d0 BEFORE [0, +INF] d1;
            d1 BEFORE [0, +INF] d2;

            // mapping of area to waypoints
            ?l1 = waypoint4;
            ?l2 = waypoint5;
            ?l3 = waypoint6; 
        }

        VALUE ExploreArea2() {

            d0 UAV.tasks._NavigateTo(?l1);
            d1 UAV.tasks._NavigateTo(?l2);
            d2 UAV.tasks._NavigateTo(?l3);

            START-START [0, 0] d0;
            d0 BEFORE [0, +INF] d1;
            d1 BEFORE [0, +INF] d2;

            // mapping of area to waypoints
            ?l1 = waypoint4;
            ?l2 = waypoint5;
            ?l3 = waypoint6; 
        }

    }
}
