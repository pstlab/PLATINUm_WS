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
        f0, f1, f10, f11, f12, f13, f14, f15, f16, f17, f18, f19, f2, f20, f21, f22, f23, f24, f25, f26, f27, f28, f29, f3, f30, f31, f32, f33, f34, f35, f36, f37, f38, f4, f5, f6, f7, f8, f9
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
            d1 Agentoperator.tasks.operatorcapphyass(?p1);
            d2 Agentoperator.tasks.operatorcapcogass(?p2);

            CONTAINS [0, +INF] [0, +INF] d1;
            CONTAINS [0, +INF] [0, +INF] d2;
            d1 BEFORE [0, +INF] d2;

            ?p1 = ?e;
            ?p2 = ?e;
        }

        VALUE Rescue(?e) {
            d1 Agentugv.tasks.ugvcapphyass(?p1);
            d2 Agentugv.tasks.ugvcapcogass(?p2);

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
