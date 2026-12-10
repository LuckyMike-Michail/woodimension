package com.woodimension.designkit

import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignIdeas
import com.woodimension.app.data.model.Occasion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignIdeasTest {
    @Test fun `every idea is a design Creative Studio can make`() {
        assertEquals(DesignIdeas.all.size, DesignIdeas.all.map { it.id }.toSet().size)
        for (idea in DesignIdeas.all) {
            val d = idea.design
            assertTrue(idea.id, d.category in Design.studioCategories)
            assertTrue(idea.id, d.category in d.shape.categories)
            assertTrue(idea.id, d.photo.isEmpty() && d.backPhoto.isEmpty())
            val made = idea.personalise(idea.sampleName, 2026)
            assertTrue(idea.id, made.text.isNotBlank() && made.text.length <= Design.MAX_TEXT_LENGTH)
            assertFalse(idea.id, made.text.contains('{'))
            assertTrue(idea.id, made.backText.length <= Design.MAX_TEXT_LENGTH && !made.backText.contains('{'))
            assertEquals(idea.title, made.name)
        }
    }

    @Test fun `names and the year are filled in, and a long name is cut to fit`() {
        val star = DesignIdeas.byId("christmas-star")!!
        assertEquals("Noah 2027", star.personalise("Noah", 2027).text)
        assertEquals(Design.MAX_TEXT_LENGTH, star.personalise("Bartholomew-Alexander", 2027).text.length)
        assertEquals("Christmas 2026", DesignIdeas.byId("christmas-keychain")!!.personalise("Ann", 2026).backText)
    }

    @Test fun `this season's ideas come first`() {
        assertTrue(Occasion.Christmas in DesignIdeas.ordered(12).first().occasions)
        assertTrue(Occasion.Christmas !in DesignIdeas.ordered(8).first().occasions || DesignIdeas.ordered(8).first() == DesignIdeas.all.first())
    }
}
