DOMAIN TRIFFID_KNOWLEDGE {

    TEMPORAL_MODULE tm = [0, 10000], 100;

    PAR_TYPE EnumerationParameterType activate = {
        true, false
    };

    PAR_TYPE EnumerationParameterType object = {
        something
    };

    PAR_TYPE EnumerationParameterType help = {
        medical
    };

    PAR_TYPE EnumerationParameterType entity = {
        f189, f190, f191, f192, f193, f194, f195, f196, f197, f198, f199, f200, f201, f202, f203, f204, f205, f206, f207, f208, f209, f210, f211, f212, f213, f214, f215, f216, f217, f218, f219, f220, f221, f222, f223, f224, f225, f226, f227, f228, f229, f230, f231, f232, f233, f234, f235, f236, f238, f239, f240, f241, f242, f243, f244, f245, f246, f247, f248, f249, f250, f251, f252, f253, f254, f255, f256, f257, f258, f259, f260, f261, f262, f263, f264, f265, f266, f267, f268, f269, f270, f271, f272, f273, f274, f275, f276, f277, f278, f279, f280, f281, f282, f283, f284, f285, f286, f287, f288, f289, f290, f291, f292, f293, f294, f295, f296, f297, f298, f299, f300, f301, f302, f303, f304, f305, f306, f307, f308, f309, f310, f311, f312, f313, f314, f315, f316, f317, f318, f319, f320, f321, f322, f323, f324, f325, f326, f327, f328, f329, f330, f331, f332, f333, f334, f335, f336, f337, f338, f339, f340, f341, f342, f343, f344, f345, f346, f347, f348, f349, f350, f351, f352, f353, f354, f355, f356, f357, f358, f359, f360, f361, f362, f363, f364, f365, f366, f367, f368, f369, f370, f371, f372, f373, f375
    };

    COMP_TYPE SingletonStateVariable MissionType(
        Idle(),
        Rescue(entity)
    ) {
        VALUE Idle() [1, +INF]
        MEETS {
            Rescue(?e);
        }

        VALUE Rescue(?e) [1, +INF]
        MEETS {
            Idle();
        }

    }

    COMP_TYPE SingletonStateVariable GroundVehicleType(
        Idle(),
        _Emergency(activate),
        _Explore(entity),
        _Follow(),
        _Freeze(activate),
        _Help(entity, help),
        _NavigateTo(entity),
        _Retreat(activate),
        _ReturnToBase(activate),
        _ReturnToBaseFetch(activate, object),
        _Stop()
    ) {
        VALUE Idle() [1, +INF]
        MEETS {
            _Emergency(?a);
            _Explore(?e);
            _Follow();
            _Freeze(?a);
            _Help(?e, ?h);
            _NavigateTo(?e);
            _Retreat(?a);
            _ReturnToBase(?a);
            _ReturnToBaseFetch(?a, ?o);
            _Stop();
        }

        VALUE _Emergency(?a) [1, 10]
        MEETS {
            Idle();
        }

        VALUE _Explore(?e) [1, 1000]
        MEETS {
            Idle();
        }

        VALUE _Follow() [1, 1000]
        MEETS {
            Idle();
        }

        VALUE _Freeze(?a) [1, 10]
        MEETS {
            Idle();
        }

        VALUE _Help(?e, ?h) [1, 1000]
        MEETS {
            Idle();
        }

        VALUE _NavigateTo(?e) [1, 1000]
        MEETS {
            Idle();
        }

        VALUE _Retreat(?a) [1, 10]
        MEETS {
            Idle();
        }

        VALUE _ReturnToBase(?a) [1, 1000]
        MEETS {
            Idle();
        }

        VALUE _ReturnToBaseFetch(?a, ?o) [1, 1000]
        MEETS {
            Idle();
        }

        VALUE _Stop() [1, 10]
        MEETS {
            Idle();
        }

    }

    COMP_TYPE SingletonStateVariable AgentoperatorType(
        Idle(),
        operatorcapcogass(entity),
        operatorcapgestcomm(entity),
        operatorcaphumandet(entity),
        operatorcapindnav(entity),
        operatorcapmovobj(entity),
        operatorcapoutnav(entity),
        operatorcapphyass(entity),
        operatorcapstruass(entity),
        operatorcaptextcomm(entity),
        operatorcapvocalcomm(entity)
    ) {
        VALUE Idle() [1, +INF]
        MEETS {
            operatorcapcogass(?e);
            operatorcapgestcomm(?e);
            operatorcaphumandet(?e);
            operatorcapindnav(?e);
            operatorcapmovobj(?e);
            operatorcapoutnav(?e);
            operatorcapphyass(?e);
            operatorcapstruass(?e);
            operatorcaptextcomm(?e);
            operatorcapvocalcomm(?e);
        }

        VALUE operatorcapcogass(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapgestcomm(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcaphumandet(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapindnav(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapmovobj(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapoutnav(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapphyass(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapstruass(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcaptextcomm(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapvocalcomm(?e) [1, +INF]
        MEETS {
            Idle();
        }

    }

    COMP_TYPE SingletonStateVariable AgentuavType(
        Idle(),
        uavcapaernav(entity),
        uavcapbuildingdet(entity),
        uavcapfiredet(entity),
        uavcaphumandet(entity)
    ) {
        VALUE Idle() [1, +INF]
        MEETS {
            uavcapaernav(?e);
            uavcapbuildingdet(?e);
            uavcapfiredet(?e);
            uavcaphumandet(?e);
        }

        VALUE uavcapaernav(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE uavcapbuildingdet(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE uavcapfiredet(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE uavcaphumandet(?e) [1, +INF]
        MEETS {
            Idle();
        }

    }

    COMP_TYPE SingletonStateVariable AgentugvType(
        Idle(),
        ugvcapcogass(entity),
        ugvcapgasdet(entity),
        ugvcaphumandet(entity),
        ugvcapindoornav(entity),
        ugvcapmovobj(entity),
        ugvcapoutdoornav(entity),
        ugvcapphyass(entity),
        ugvcapsmokedet(entity),
        ugvcaptelcomm(entity),
        ugvcapvocalcomm(entity)
    ) {
        VALUE Idle() [1, +INF]
        MEETS {
            ugvcapcogass(?e);
            ugvcapgasdet(?e);
            ugvcaphumandet(?e);
            ugvcapindoornav(?e);
            ugvcapmovobj(?e);
            ugvcapoutdoornav(?e);
            ugvcapphyass(?e);
            ugvcapsmokedet(?e);
            ugvcaptelcomm(?e);
            ugvcapvocalcomm(?e);
        }

        VALUE ugvcapcogass(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapgasdet(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcaphumandet(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapindoornav(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapmovobj(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapoutdoornav(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapphyass(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapsmokedet(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcaptelcomm(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapvocalcomm(?e) [1, +INF]
        MEETS {
            Idle();
        }

    }

    COMPONENT Mission {FLEXIBLE goal(functional)} : MissionType;
    COMPONENT Agentoperator {FLEXIBLE tasks(primitive)} : AgentoperatorType;
    COMPONENT Agentuav {FLEXIBLE tasks(primitive)} : AgentuavType;
    COMPONENT Agentugv {FLEXIBLE tasks(primitive)} : AgentugvType;
    COMPONENT UGV {FLEXIBLE tasks(primitive)} : GroundVehicleType;

    SYNCHRONIZE Mission.goal {
        VALUE Rescue(?e) {
            d1 Agentugv.tasks.ugvcapphyass(?p1);
            d2 Agentugv.tasks.ugvcapcogass(?p2);

            CONTAINS [0, +INF] [0, +INF] d1;
            CONTAINS [0, +INF] [0, +INF] d2;
            d1 BEFORE [0, +INF] d2;

            ?p1 = ?e;
            ?p2 = ?e;
        }

        VALUE Rescue(?e) {
            d1 Agentoperator.tasks.operatorcapphyass(?p1);
            d2 Agentoperator.tasks.operatorcapcogass(?p2);

            CONTAINS [0, +INF] [0, +INF] d1;
            CONTAINS [0, +INF] [0, +INF] d2;
            d1 BEFORE [0, +INF] d2;

            ?p1 = ?e;
            ?p2 = ?e;
        }

    }

    SYNCHRONIZE Agentugv.tasks {
        VALUE ugvcapcogass(?e) {
            c1 UGV.tasks._NavigateTo(?p1);

            MET-BY c1;

            ?p1 = ?e;
        }

        VALUE ugvcapphyass(?e) {
            c1 UGV.tasks._NavigateTo(?p1);

            MET-BY c1;

            ?p1 = ?e;
        }

    }
}
