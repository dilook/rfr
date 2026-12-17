import {Box, Container, Tab, Tabs, Typography} from "@mui/material"
import {SyntheticEvent, useState} from "react";
import {TabPanel} from "../../components/TabPanel";
import {AllTable} from "../../components/PeopleTable/AllTable";
import {InvitationsTable} from "../../components/PeopleTable/InvitationsTable";
import {OutcomeInvitationsTable} from "../../components/PeopleTable/OutcomeInvitationsTable";
import {FriendsTable} from "../../components/PeopleTable/FriendsTable";

export const PeoplePage = () => {

    const [tabValue, setTabValue] = useState("friends");
    const handleChangeTab = (_event: SyntheticEvent<Element, Event>, value: string) => {
        setTabValue(value);
    }

    const resolveTab = () => {
        switch (tabValue) {
            case "all":
                return (
                    <TabPanel value="all">
                        <AllTable/>
                    </TabPanel>
                );
            case "income":
                return (
                    <TabPanel value="income">
                        <InvitationsTable/>
                    </TabPanel>
                );
            case "outcome":
                return (
                    <TabPanel value="outcome">
                        <OutcomeInvitationsTable/>
                    </TabPanel>
                );
            case "friends":
                return (
                    <TabPanel value="friends">
                        <FriendsTable/>
                    </TabPanel>
                );
        }
    }

    return (
        <Container maxWidth="lg" sx={{pb: 6}}>
            <Typography variant="h4" component="h2" sx={{mb: 2}}>
                People
            </Typography>
            <Box sx={{width: '100%', borderBottom: 1, borderColor: "divider", mb: 3}}>
                <Tabs
                    value={tabValue}
                    onChange={handleChangeTab}
                    aria-label="People tabs"
                    variant="scrollable"
                    allowScrollButtonsMobile
                >
                    <Tab label="Friends" value="friends" id="simple-tab-friends"
                         aria-controls={tabValue === "friends" ? "simple-tabpanel-friends" : undefined}/>
                    <Tab label="All People" value="all" id="simple-tab-all"
                         aria-controls={tabValue === "all" ? "simple-tabpanel-all" : undefined}/>
                    <Tab label="Outcome invitations" value="outcome" id="simple-tab-outcome"
                         aria-controls={tabValue === "outcome" ? "simple-tabpanel-outcome" : undefined}/>
                    <Tab label="Income invitations" value="income" id="simple-tab-income"
                         aria-controls={tabValue === "income" ? "simple-tabpanel-income" : undefined}/>
                </Tabs>
            </Box>
            {
                resolveTab()
            }
        </Container>
    )
}
